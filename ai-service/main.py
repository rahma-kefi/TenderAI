import os
import re
import json
import logging
import io

import pdfplumber
from fastapi import FastAPI, HTTPException, File, UploadFile, Form
from pydantic import BaseModel, Field
from typing import List, Optional

from langchain_openai import ChatOpenAI
from langchain_core.prompts import ChatPromptTemplate
from dotenv import load_dotenv

load_dotenv()

logging.basicConfig(level=logging.INFO)
log = logging.getLogger("tenderai-ia")

app = FastAPI(
    title="TenderAI - Service IA",
    description="Service d'extraction automatique d'exigences, jalons et matrice de conformité depuis un cahier des charges PDF.",
    version="3.0.0"
)

OPENROUTER_API_KEY = os.getenv("OPENROUTER_API_KEY")

# ─── Liste de modèles gratuits utilisés en fallback ─────────────────────────
# Si le premier modèle est indisponible (429 ou 500), on essaie automatiquement
# le suivant dans la liste, dans l'ordre défini ici.
MODELES_FALLBACK = [
    #"nvidia/nemotron-3-ultra-550b-a55b:free",
    "nvidia/nemotron-3-super-120b-a12b:free",
    "mistralai/mistral-nemo:free"
]

def creer_llm(model: str) -> ChatOpenAI:
    """Crée une instance LLM pour le modèle donné via OpenRouter."""
    return ChatOpenAI(
        model=model,
        base_url="https://openrouter.ai/api/v1",
        api_key=OPENROUTER_API_KEY,
        temperature=0.0,
        max_tokens=16000,
        timeout=90,          # Abandon après 90 s si le modèle ne répond pas
        max_retries=0,       # Pas de retry interne — le fallback gère déjà les essais
    )

# ─── Modèles Pydantic — Extraction classique ─────────────────────────────────

class ExigenceExtraiteDto(BaseModel):
    type: str = Field(..., description="Code du type d'exigence : PROFIL, TECHNOLOGIE ou CONFORMITE")
    libelle: str = Field(..., description="Titre court et précis de l'exigence")
    description: Optional[str] = Field(None, description="Détail ou contexte supplémentaire (optionnel)")
    niveau: int = Field(..., ge=1, le=5, description="Niveau de priorité de 1 (Critique) à 5 (Faible)")
    numero_lot: Optional[str] = Field(None, description="numéro du lot concerné")
    page_source: int = Field(..., description="Numéro de la page du PDF source")


class JalonExtraitDto(BaseModel):
    libelle: str = Field(..., description="Intitulé du jalon (ex: Remise des offres)")
    #date_prevue: str = Field(..., description="Date au format dd/MM/yyyy (ex: 25/12/2024)")
    #numero_lot: Optional[str] = Field(None, description="numéro du lot concerné")
    page_source: int = Field(..., description="Numéro de la page du PDF source")


class LotExtraitDto(BaseModel):
    numero: str = Field(..., description="Identifiant du lot (ex: 'Lot 1', '1', 'A')")
    intitule: str = Field(..., description="Intitulé complet du lot")
    page_debut: Optional[int] = Field(None, description="Première page du lot dans le CDC")
    page_fin: Optional[int] = Field(None, description="Dernière page du lot dans le CDC")


class ExtractionIaResponse(BaseModel):
    appelOffresId: int
    lotsExtraits: List[LotExtraitDto] = []
    exigencesExtraites: List[ExigenceExtraiteDto] = []
    jalonsExtraits: List[JalonExtraitDto] = []


# ─── Modèles Pydantic — Matrice de conformité ────────────────────────────────

class LigneMatrice(BaseModel):
    """
    Représente une ligne de la matrice de conformité.
    Chaque ligne correspond à une exigence du cahier des charges
    et évalue la capacité de l'unité à y répondre.
    """
    categorie: str = Field(
        ...,
        description="Catégorie de l'exigence : PROFIL, TECHNOLOGIE ou CONFORMITE"
    )
    libelle: str = Field(
        ...,
        description="Intitulé court de l'exigence (max 150 caractères)"
    )
    niveau: str = Field(
        ...,
        description="Niveau de criticité : CRITIQUE, HAUTE, MOYENNE, BASSE ou FAIBLE"
    )
    conformite: str = Field(
        ...,
        description="Niveau de conformité de l'unité : OUI, PARTIEL ou NON"
    )
    justification: str = Field(
        ...,
        description="Explication concise de la conformité ou non-conformité"
    )
    action_requise: str = Field(
        ...,
        description="Action concrète à mener pour satisfaire l'exigence"
    )
    page_source: int = Field(
        ...,
        description="Numéro de la page du PDF source"
    )


class MatriceConformiteResponse(BaseModel):
    """
    Réponse complète de la matrice de conformité générée par l'IA.
    Contient un score pondéré par niveau de criticité et toutes les lignes d'analyse.
    """
    appelOffresId: int = Field(..., description="Identifiant de l'appel d'offres analysé")
    scoreConformite: int = Field(
        ...,
        ge=0,
        le=100,
        description=(
            "Score de conformité global pondéré (0-100). "
            "Les exigences CRITIQUES ont un poids de 5, HAUTE=4, MOYENNE=3, BASSE=2, FAIBLE=1. "
            "OUI = 100% du poids, PARTIEL = 50%, NON = 0%."
        )
    )
    lignes: List[LigneMatrice] = Field(
        default=[],
        description="Liste de toutes les lignes de la matrice, une par exigence"
    )


# ─── Fonctions utilitaires ───────────────────────────────────────────────────

def extraire_texte_pdf(contenu_pdf: bytes) -> tuple[str, int]:
    """Extrait le texte d'un PDF donné en bytes, retourne (texte, nb_pages)."""
    texte_complet = ""
    nb_pages = 0
    with pdfplumber.open(io.BytesIO(contenu_pdf)) as pdf:
        nb_pages = len(pdf.pages)
        for i, page in enumerate(pdf.pages):
            texte_page = page.extract_text() or ""
            texte_complet += f"\n\n--- PAGE {i + 1} ---\n{texte_page}"
    log.info(f"[IA] PDF lu : {nb_pages} pages, {len(texte_complet)} caractères extraits")
    return texte_complet, nb_pages




def appeler_llm(texte_cdc: str, appel_offres_id: int) -> ExtractionIaResponse:
    """Appelle le LLM pour extraire les lots, exigences et jalons du cahier des charges."""
    prompt = ChatPromptTemplate.from_messages([
        ("system", """Tu es un expert en appels d'offres publics et en ingénierie des exigences.
Ta mission est d'analyser un cahier des charges et d'en extraire des informations structurées.

Le JSON doit respecter EXACTEMENT ce schéma :

{{
  "appelOffresId": 123,
  "lotsExtraits": [
      {{
        "numero": "identifiant du lot",
        "intitule": "Intitulé complet et explicite",
        "page_debut": 1,
        "page_fin": 2
      }}
    ],
  "exigencesExtraites": [
    {{
      "type": "PROFIL",
      "libelle": "Titre court",
      "description": "Détail",
      "niveau": 1,
      "numero_lot": "numero du lot ou null",
      "page_source": 1
    }}
  ],
  "jalonsExtraits": [
    {{
      "libelle": "Intitulé du jalon",
      "date_prevue": "25/12/2024",
      "page_source": 1
    }}
  ]
}}

Règles pour les LOTS :
- Un lot est une subdivision du marché, identifiée dans le CDC par un intitulé explicite (ex: "Lot 1 : ...", "Tranche A", "Phase 1 - ..."), généralement dans une section "Allotissement" ou "Décomposition en lots"
- Si le CDC n'est PAS décomposé en lots (marché unique, non alloti), retourne "lotsExtraits": [] et mets "numero_lot": null pour toutes les exigences

- Ne confonds pas un lot avec une simple section ou un chapitre du document — un lot correspond à un périmètre contractuel distinct, généralement évaluable et attribuable séparément
- page_debut et page_fin délimitent la section du document consacrée à ce lot
  (souvent une sous-section dédiée). Si le lot n'est mentionné que sur une seule
  page, page_debut = page_fin.
- Le "intitule" doit être explicite et complet : il doit résumer le périmètre du lot
  en une phrase (ex: "Fourniture et installation d'équipements réseau sur 3 sites"),
  pas juste un titre générique comme "Lot informatique"

Règles pour les EXIGENCES :
- Les types valides sont UNIQUEMENT : PROFIL, TECHNOLOGIE, CONFORMITE
  - PROFIL      : profils humains requis (compétences, certifications, années d'expérience, diplômes)
  - TECHNOLOGIE : technologies, outils, langages, frameworks, infrastructures demandés
  - CONFORMITE  : normes, réglementations, standards, contraintes légales ou contractuelles
- Sois exhaustif : extrait TOUTES les exigences pertinentes, y compris celles formulées de façon implicite

Règles pour le NIVEAU (1 à 5) — base ton évaluation sur les marqueurs linguistiques précis du texte, pas sur une impression générale :

  niveau 1 = CRITIQUE (éliminatoire)
    Indices textuels : "obligatoire", "impératif", "sous peine de rejet/d'exclusion",
    "condition de recevabilité", "exigé sous peine de nullité de l'offre", verbe "devoir"
    à la forme impérative absolue sans nuance.
    -> L'absence de cette exigence entraînerait le rejet de la candidature.

  niveau 2 = HAUTE (fortement pondérée, non éliminatoire)
    Indices textuels : "devra", "est requis", "est demandé", critère explicitement noté
    dans la grille d'évaluation avec un poids important, sans mention de rejet automatique.
    -> Influence significativement la note technique mais ne disqualifie pas si absente.

  niveau 3 = MOYENNE (attendue par défaut)
    Indices textuels : formulation descriptive standard sans qualificatif d'obligation
    ni de caractère optionnel ("le soumissionnaire propose...", "le système permet...").
    -> Exigence fonctionnelle normale du cahier des charges, sans mention explicite de priorité.

  niveau 4 = BASSE (souhaitable, optionnelle)
    Indices textuels : "de préférence", "sera un atout", "souhaité", "apprécié",
    "dans la mesure du possible", "à défaut".
    -> Valorisée si présente mais non pénalisante si absente.

  niveau 5 = FAIBLE (indicative, bonus mineur)
    Indices textuels : "peut être", "à titre informatif", "facultatif", "en option",
    mention en annexe ou en remarque sans lien direct avec l'évaluation.
    -> Impact négligeable sur l'évaluation de l'offre.

  En cas de doute entre deux niveaux adjacents, choisis le niveau le plus élevé
  (le plus contraignant) si le texte contient un verbe d'obligation, même implicite.

Règles pour les JALONS :
- Un jalon est une date ou échéance clé du projet (remise des offres, notification,
  début d'exécution, livraison, réception provisoire/définitive, etc.)
- Si une date est relative (ex: "3 mois après notification") sans date calendaire
  explicite, mets "date_prevue": null et précise le délai dans "libelle"

Règle générale :
- Chaque "page_source" doit correspondre à la page réelle où l'information a été trouvée
- Ne retourne AUCUN texte hors du JSON"""),

        ("human", """Voici le cahier des charges à analyser (ID de l'appel d'offres : {appel_offres_id}) :

{texte_cdc}

Retourne le JSON structuré.""")

    ])

    messages = prompt.format_messages(
        appel_offres_id=appel_offres_id,
        texte_cdc=texte_cdc[:60000]
    )

    log.info(f"[IA] Envoi au LLM ({len(texte_cdc)} caractères de texte)...")

    # Tentative sur chaque modèle de la liste de fallback, dans l'ordre
    derniere_erreur = None
    resultat = None

    for modele in MODELES_FALLBACK:
        try:
            log.info(f"[IA] Essai avec le modèle : {modele}")
            llm = creer_llm(modele)
            reponse_brute = llm.invoke(messages)
            contenu = reponse_brute.content
            
            # Extraction du JSON
            match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", contenu, re.DOTALL)
            if match:
                json_str = match.group(1)
            else:
                start_idx = contenu.find('{')
                end_idx = contenu.rfind('}')
                if start_idx != -1 and end_idx != -1 and end_idx > start_idx:
                    json_str = contenu[start_idx:end_idx+1]
                else:
                    raise ValueError(f"Pas de JSON trouvé. Début de la réponse: {contenu[:200]}")
            
            # Parsing du JSON
            data = json.loads(json_str)
            resultat = ExtractionIaResponse(**data)
            
            log.info(f"[IA] Succès avec le modèle : {modele}")
            return resultat

        except Exception as e:
            log.warning(f"[IA] Échec avec le modèle {modele} : {e}")
            derniere_erreur = e
            continue  # On essaie le modèle suivant

    # Si on arrive ici, tous les modèles ont échoué
    log.error(f"[IA] Tous les modèles de fallback ont échoué. Dernière erreur : {derniere_erreur}")
    raise HTTPException(
        status_code=500,
        detail=f"Impossible de générer une réponse valide. Dernière erreur : {derniere_erreur}"
    )


def appeler_llm_matrice(texte_cdc: str, appel_offres_id: int) -> MatriceConformiteResponse:
    """
    Appelle le LLM pour générer la matrice de conformité.

    Le score est pondéré par niveau de criticité :
      - CRITIQUE = poids 5, HAUTE = 4, MOYENNE = 3, BASSE = 2, FAIBLE = 1
      - OUI = 100% du poids, PARTIEL = 50%, NON = 0%
    Le LLM calcule et retourne directement le score pondéré final.
    """
    prompt = ChatPromptTemplate.from_messages([
        ("system", """Tu es un expert en qualification commerciale d'appels d'offres publics.
Ta mission est d'analyser un cahier des charges et de générer une matrice de conformité structurée
pour permettre à une unité commerciale de qualifier rapidement l'opportunité.

Le JSON doit respecter EXACTEMENT ce schéma :

{{
  "appelOffresId": 123,
  "scoreConformite": 85,
  "lignes": [
    {{
      "categorie": "PROFIL",
      "libelle": "Intitulé court",
      "niveau": "CRITIQUE",
      "conformite": "OUI",
      "justification": "Explication concise",
      "action_requise": "Action concrète ou 'Aucune.'",
      "page_source": 1
    }}
  ]
}}

Règles de catégorisation :
- PROFIL      : profils humains requis (compétences, certifications, expériences)
- TECHNOLOGIE : technologies, outils, langages, frameworks, plateformes demandés
- CONFORMITE  : normes ISO, réglementations, standards légaux, contraintes administratives

Règles de niveau de criticité :
- CRITIQUE : exigence éliminatoire, l'absence entraîne le rejet de l'offre
- HAUTE    : exigence fortement valorisée dans l'évaluation
- MOYENNE  : exigence standard, attendue mais non différenciante
- BASSE    : exigence secondaire, peu pondérée dans l'évaluation
- FAIBLE   : exigence accessoire ou optionnelle

Règles pour la conformité (évalue la capacité d'une entreprise de services informatiques tunisienne standard) :
- OUI     : l'exigence peut être satisfaite avec les ressources habituelles du secteur
- PARTIEL : l'exigence peut être partiellement satisfaite ou nécessite un effort supplémentaire
- NON     : l'exigence est très difficile ou impossible à satisfaire sans investissement majeur

Règle de calcul du scoreConformite (score pondéré) :
  Poids par niveau : CRITIQUE=5, HAUTE=4, MOYENNE=3, BASSE=2, FAIBLE=1
  Score ligne : OUI → 100% du poids | PARTIEL → 50% du poids | NON → 0%
  scoreConformite = round( (somme des scores lignes) / (somme des poids) * 100 )

Règles générales :
- Extrait les 15 exigences les plus importantes et représentatives du document (pour éviter que la réponse ne soit trop longue).
- Sois précis et concis dans les justifications.
- Ne retourne AUCUN texte hors du JSON"""),

        ("human", """Voici le cahier des charges à analyser (ID de l'appel d'offres : {appel_offres_id}) :

{texte_cdc}

Génère la matrice de conformité complète au format JSON.""")
    ])

    messages = prompt.format_messages(
        appel_offres_id=appel_offres_id,
        texte_cdc=texte_cdc[:60000]  # Limite à 60 000 caractères pour rester dans le contexte LLM
    )

    log.info(f"[IA] [Matrice] Envoi au LLM ({len(texte_cdc)} caractères de texte)...")

    # Tentative sur chaque modèle de la liste de fallback, dans l'ordre
    derniere_erreur = None
    resultat = None

    for modele in MODELES_FALLBACK:
        try:
            log.info(f"[IA] [Matrice] Essai avec le modèle : {modele}")
            llm = creer_llm(modele)
            reponse_brute = llm.invoke(messages)
            contenu = reponse_brute.content
            
            # Extraction du JSON
            match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", contenu, re.DOTALL)
            if match:
                json_str = match.group(1)
            else:
                start_idx = contenu.find('{')
                end_idx = contenu.rfind('}')
                if start_idx != -1 and end_idx != -1 and end_idx > start_idx:
                    json_str = contenu[start_idx:end_idx+1]
                else:
                    raise ValueError(f"Pas de JSON trouvé. Début de la réponse: {contenu[:200]}")
            
            # Parsing du JSON
            data = json.loads(json_str)
            resultat = MatriceConformiteResponse(**data)
            
            log.info(f"[IA] [Matrice] Succès avec le modèle : {modele}")
            return resultat

        except Exception as e:
            log.warning(f"[IA] [Matrice] Échec avec le modèle {modele} : {e}")
            derniere_erreur = e
            continue  # On essaie le modèle suivant

    # Si on arrive ici, tous les modèles ont échoué
    log.error(f"[IA] [Matrice] Tous les modèles de fallback ont échoué. Dernière erreur : {derniere_erreur}")
    raise HTTPException(
        status_code=500,
        detail=f"Impossible de générer une matrice valide. Dernière erreur : {derniere_erreur}"
    )


# ─── Endpoints ───────────────────────────────────────────────────────────────

@app.post(
    "/extract",
    response_model=ExtractionIaResponse,
    summary="Extraire les exigences et jalons depuis un PDF envoyé en multipart",
    description="""
    Reçoit le PDF directement depuis le backend Spring Boot en multipart/form-data.
    Le backend envoie le fichier PDF et l'identifiant de l'AO.
    Ce service extrait le texte, interroge le LLM, et retourne les exigences et jalons.
    """
)
async def extraire(
    file: UploadFile = File(..., description="Le document PDF du cahier des charges"),
    appel_offres_id: int = Form(..., description="L'identifiant de l'Appel d'Offres")
) -> ExtractionIaResponse:
    log.info(f"[IA] === Début extraction pour AO id={appel_offres_id} ===")

    contenu_pdf = await file.read()
    if not contenu_pdf:
        raise HTTPException(status_code=400, detail="Le fichier PDF reçu est vide.")

    texte_cdc, nb_pages = extraire_texte_pdf(contenu_pdf)

    if not texte_cdc.strip():
        log.warning(f"[IA] PDF vide ou illisible pour AO id={appel_offres_id}")
        return ExtractionIaResponse(appelOffresId=appel_offres_id)

    resultat = appeler_llm(texte_cdc, appel_offres_id)

    log.info(
        f"[IA] === Extraction terminée : "
        f"{len(resultat.exigencesExtraites)} exigences, "
        f"{len(resultat.jalonsExtraits)} jalons ==="
    )
    return resultat


@app.post(
    "/matrice-conformite",
    response_model=MatriceConformiteResponse,
    summary="Générer la matrice de conformité depuis un PDF envoyé en multipart",
    description="""
    Reçoit le PDF en multipart/form-data depuis le backend Spring Boot.
    Analyse le cahier des charges et génère une matrice de conformité structurée
    avec un score pondéré par niveau de criticité (CRITIQUE=5, HAUTE=4, MOYENNE=3, BASSE=2, FAIBLE=1).
    Accessible uniquement aux rôles COMMERCIAL et CHEF_PROJET (contrôle effectué par le backend).
    Retourne un JSON complet avec score global et une ligne d'analyse par exigence.
    """
)
async def generer_matrice(
    file: UploadFile = File(..., description="Le document PDF du cahier des charges"),
    appel_offres_id: int = Form(..., description="L'identifiant de l'Appel d'Offres")
) -> MatriceConformiteResponse:
    log.info(f"[IA] === Début génération matrice pour AO id={appel_offres_id} ===")

    # Lecture et validation du PDF reçu
    contenu_pdf = await file.read()
    if not contenu_pdf:
        raise HTTPException(status_code=400, detail="Le fichier PDF reçu est vide.")

    # Extraction du texte brut depuis le PDF
    texte_cdc, nb_pages = extraire_texte_pdf(contenu_pdf)

    if not texte_cdc.strip():
        log.warning(f"[IA] [Matrice] PDF vide ou illisible pour AO id={appel_offres_id}")
        # Retourne une matrice vide avec score 0 si le PDF est illisible
        return MatriceConformiteResponse(
            appelOffresId=appel_offres_id,
            scoreConformite=0,
            lignes=[]
        )

    # Appel au LLM pour générer la matrice de conformité
    resultat = appeler_llm_matrice(texte_cdc, appel_offres_id)

    log.info(
        f"[IA] === Matrice terminée : "
        f"{len(resultat.lignes)} lignes, score={resultat.scoreConformite}% ==="
    )
    return resultat


@app.get("/health", summary="Vérification de l'état du service")
def health_check():
    """Endpoint de santé utilisé par le Gateway et Docker."""
    return {"status": "UP", "service": "tenderai-ia"}
