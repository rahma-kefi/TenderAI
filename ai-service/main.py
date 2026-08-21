import os
import re
import json
import logging
import io

import httpx
import pdfplumber
from fastapi import FastAPI, HTTPException, File, UploadFile, Form
from pydantic import BaseModel, Field
from typing import List, Optional, Literal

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

# ─── Liste de secours (utilisée si l'API OpenRouter est injoignable au démarrage) ──
# Modèles gratuits vérifiés et fonctionnels au 2026-08-20.
# Mettre à jour manuellement si ces modèles disparaissent.
MODELES_FALLBACK_SECOURS = [
    #"dots-studio/dots-3-note-preview:free",
    #"poolside/laguna-s-2.1:free",
    "nvidia/nemotron-3.5-lightning:free",
    "liquid/lfm-2.5-2.6b:free",
]

def _charger_modeles_gratuits_openrouter() -> list[str]:
    """
    Interroge l'API OpenRouter pour récupérer dynamiquement la liste des modèles
    gratuits (prompt=0, completion=0) avec un contexte ≥ 32 000 tokens.

    Trie les modèles par taille de contexte décroissante pour favoriser les plus
    capables en premier.

    Retourne MODELES_FALLBACK_SECOURS si l'API est injoignable.
    """
    try:
        resp = httpx.get(
            "https://openrouter.ai/api/v1/models",
            timeout=10,
            headers={"Authorization": f"Bearer {OPENROUTER_API_KEY}"} if OPENROUTER_API_KEY else {},
        )
        resp.raise_for_status()
        data = resp.json().get("data", [])

        modeles_gratuits = []
        for m in data:
            pricing = m.get("pricing", {})
            try:
                if float(pricing.get("prompt", 1)) == 0.0 and float(pricing.get("completion", 1)) == 0.0:
                    ctx = m.get("context_length", 0) or 0
                    if ctx >= 32_000:
                        modeles_gratuits.append((ctx, m["id"]))
            except (ValueError, TypeError):
                continue

        if not modeles_gratuits:
            log.warning("[IA] Aucun modèle gratuit trouvé via l'API OpenRouter — utilisation de la liste de secours.")
            return MODELES_FALLBACK_SECOURS

        # Tri par contexte décroissant (les plus grands contextes en premier)
        modeles_gratuits.sort(key=lambda x: x[0], reverse=True)
        liste = [m_id for _, m_id in modeles_gratuits]
        log.info(f"[IA] {len(liste)} modèles gratuits chargés depuis OpenRouter : {liste}")
        return liste

    except Exception as e:
        log.warning(f"[IA] Impossible de charger la liste des modèles depuis OpenRouter ({e}) — utilisation de la liste de secours.")
        return MODELES_FALLBACK_SECOURS


# Chargement au démarrage — liste dynamique des modèles gratuits disponibles
MODELES_FALLBACK: list[str] = _charger_modeles_gratuits_openrouter()


def creer_llm(model: str) -> ChatOpenAI:
    """Crée une instance LLM pour le modèle donné via OpenRouter."""
    return ChatOpenAI(
        model=model,
        base_url="https://openrouter.ai/api/v1",
        api_key=OPENROUTER_API_KEY,
        temperature=0.0,
        max_tokens=16000,
        timeout=9000,
        max_retries=0,       # Pas de retry interne — le fallback gère déjà les essais
    )


# AJOUT : calcul du score pondéré en Python plutôt que par le LLM -- une somme
# pondérée sur 15 lignes est le genre de calcul où un LLM se trompe facilement,
# et l'erreur serait invisible (le JSON reste valide, seul le chiffre est faux).
POIDS_NIVEAU = {"CRITIQUE": 5, "HAUTE": 4, "MOYENNE": 3, "BASSE": 2, "FAIBLE": 1}
SCORE_PAR_CONFORMITE = {"CONFORME": 1.0, "PARTIEL": 0.5, "NON_CONFORME": 0.0}


def calculer_score(lignes: list[dict]) -> int:
    """Score pondéré 0-100 à partir des lignes déjà jugées par le LLM.
    Le LLM ne fournit que des jugements catégoriels (niveau, conformite) --
    l'arithmétique est faite ici, déterministe et vérifiable."""
    if not lignes:
        return 0
    poids_total = sum(POIDS_NIVEAU.get(l.get("niveau"), 1) for l in lignes)
    if poids_total == 0:
        return 0
    score_pondere = sum(
        POIDS_NIVEAU.get(l.get("niveau"), 1) * SCORE_PAR_CONFORMITE.get(l.get("conformite"), 0.0)
        for l in lignes
    )
    return round(100 * score_pondere / poids_total)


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
    intitule: str = Field(..., max_length=200, description="Intitulé court du lot (200 caractères max)")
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
    et évalue la capacité de l'entreprise à y répondre.
    """
    exigence: str = Field(
        ...,
        description="L'exigence extraite du cahier des charges"
    )
    niveau: str = Field(
        ...,
        description="Niveau de criticité : CRITIQUE, HAUTE, MOYENNE, BASSE ou FAIBLE"
    )
    conformite: Literal["CONFORME", "PARTIEL", "NON_CONFORME"] = Field(
        ...,
        description="Niveau de conformité de l'entreprise : CONFORME, PARTIEL ou NON_CONFORME"
    )
    preuve: str = Field(
        ...,
        description="Les profils/ressources de l'entreprise (ou leur absence) justifiant ce niveau de conformité"
    )
    commentaire: str = Field(
        ...,
        description="Explication ou commentaire sur la conformité et les éventuelles actions requises"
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
            "Score de conformité global pondéré (0-100), calculé côté serveur par "
            "calculer_score() -- jamais par le LLM. Poids : CRITIQUE=5, HAUTE=4, "
            "MOYENNE=3, BASSE=2, FAIBLE=1. CONFORME=100% du poids, PARTIEL=50%, NON_CONFORME=0%."
        )
    )
    lignes: List[LigneMatrice] = Field(
        default=[],
        description="Liste de toutes les lignes de la matrice, une par exigence"
    )



class CandidatDTO(BaseModel):
    id: int
    type_candidat: str   # "competence" | "certificat" | "experience_domaine"
    libelle: str
    details: str          # ex: "obtenu 2023, expire 2026"

class CompareIaRequest(BaseModel):
    exigence_id: int
    texte_exigence: str
    type_exigence: str
    niveau: int
    candidats: list[CandidatDTO]

class CompareIaResponse(BaseModel):
    statut: Literal["CONFORME", "PARTIEL", "NON_CONFORME"]
    justification: str
    preuves_ids: list[int]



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
- Oublie le découpage complexe. Divise TOUJOURS les exigences en grandes catégories fonctionnelles qui serviront de "lots".
- Utilise de préférence ces catégories génériques (et SEULEMENT si tu trouves des exigences qui vont dedans) :
  1. numero: "TECHNIQUE" (pour les exigences techniques, fonctionnelles, d'architecture, de sécurité, logiciels, matériel)
  2. numero: "PROFILS" (pour les exigences humaines, compétences, expérience, certifications, CVs de l'équipe)
  3. numero: "LIVRAISON" (pour l'organisation, les délais, la livraison, la maintenance, les livrables)
  4. numero: "ADMINISTRATIF" (pour les pièces administratives, garanties, conformité juridique)
  5. numero: "FINANCIER" (pour les prix, modalités de paiement, pénalités)
- Si une exigence ne rentre VRAIMENT dans aucune de ces catégories, tu peux créer une nouvelle catégorie (son `numero` doit être UN SEUL MOT EN MAJUSCULES, ex: "FORMATION").
- RÈGLE ABSOLUE : NE CRÉE JAMAIS UN LOT S'IL NE CONTIENT AUCUNE EXIGENCE. 
  (Exemple: Si aucune exigence sur les profils n'est trouvée, n'inclus pas le lot "PROFILS" dans la liste).
- Chaque exigence extraite doit obligatoirement avoir son "numero_lot" défini avec le `numero` du lot correspondant ("TECHNIQUE", "PROFILS", etc.).
- Le "intitule" doit être une phrase courte qui décrit le lot (ex: "Exigences techniques et logicielles", "Compétences de l'équipe", "Garanties et pénalités").
  IMPORTANT : l'intitulé ne doit JAMAIS dépasser 150 caractères.
- Pour page_debut et page_fin, mets une estimation (ou la première/dernière page de la section).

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


def appeler_llm_matrice(texte_cdc: str, appel_offres_id: int, profil_entreprise: str = "") -> MatriceConformiteResponse:
    """
    Appelle le LLM pour générer la matrice de conformité.
    # AJOUT : Intégration du profil de l'entreprise (données réelles) pour que le LLM évalue la conformité de façon fiable,
    # sans deviner ce qui existe ou non dans l'entreprise.

    Le score est pondéré par niveau de criticité :
      - CRITIQUE = poids 5, HAUTE = 4, MOYENNE = 3, BASSE = 2, FAIBLE = 1
      - CONFORME = 100% du poids, PARTIEL = 50%, NON_CONFORME = 0%
    # MODIFICATION : le LLM ne calcule plus le score -- voir calculer_score().
    """
    prompt = ChatPromptTemplate.from_messages([
        ("system", """Tu es un expert en qualification commerciale d'appels d'offres publics.
Ta mission est d'analyser un cahier des charges et de générer une matrice de conformité structurée
pour permettre à une unité commerciale de qualifier rapidement l'opportunité.

Le JSON doit respecter EXACTEMENT ce schéma :

{{
  "appelOffresId": 123,
  "lignes": [
    {{
      "exigence": "Intitulé et détail de l'exigence extraite",
      "niveau": "CRITIQUE, HAUTE, MOYENNE, BASSE ou FAIBLE",
      "conformite": "CONFORME",
      "preuve": "Les éléments précis du profil de l'entreprise (ou leur absence)",
      "commentaire": "Commentaire justifiant l'évaluation"
    }}
  ]
}}

Règles de niveau de criticité :
- CRITIQUE : exigence éliminatoire, l'absence entraîne le rejet de l'offre
- HAUTE    : exigence fortement valorisée dans l'évaluation
- MOYENNE  : exigence standard, attendue mais non différenciante
- BASSE    : exigence secondaire, peu pondérée dans l'évaluation
- FAIBLE   : exigence accessoire ou optionnelle

Règles pour la conformité :
Tu dois impérativement te baser sur le "Profil de l'entreprise" (compétences, certifications, domaines d'expérience) fourni ci-dessous pour évaluer la conformité. Ne devine pas les capacités de l'entreprise.
- CONFORME     : l'exigence est satisfaite par les ressources (compétences, expériences, certificats) présentes dans le profil de l'entreprise.
- PARTIEL      : l'exigence est partiellement couverte par le profil ou nécessite un ajustement mineur.
- NON_CONFORME : l'exigence n'est pas couverte par le profil de l'entreprise fourni.

# MODIFICATION : scoreConformite n'est plus demandé au LLM (le calcul pondéré sur
# plusieurs lignes n'est pas fiable venant d'un LLM) -- calculé côté serveur par
# calculer_score(), à partir du "niveau" et du "conformite" de chaque ligne.
Ne retourne PAS "scoreConformite" dans le JSON, uniquement "lignes".

Règles générales :
- Extrait les 15 exigences les plus importantes et représentatives du document (pour éviter que la réponse ne soit trop longue).
- Sois précis et concis dans les justifications.
- Ne retourne AUCUN texte hors du JSON"""),

        ("human", """Voici le cahier des charges à analyser (ID de l'appel d'offres : {appel_offres_id}) :

{texte_cdc}

# AJOUT : Injection des données de l'entreprise dans le prompt pour l'analyse
Voici le profil et les données de l'entreprise (compétences, certifications, domaines d'expérience) :
{profil_entreprise}

Génère la matrice de conformité complète au format JSON en te basant impérativement sur le profil de l'entreprise fourni ci-dessus pour évaluer la conformité.""")
    ])

    messages = prompt.format_messages(
        appel_offres_id=appel_offres_id,
        texte_cdc=texte_cdc[:60000],  # Limite à 60 000 caractères pour rester dans le contexte LLM
        profil_entreprise=profil_entreprise # AJOUT : Passage de la variable au template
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
            data["scoreConformite"] = calculer_score(data.get("lignes", []))  # AJOUT : calcul fiable, pas celui du LLM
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
    appel_offres_id: int = Form(..., description="L'identifiant de l'Appel d'Offres"),
    # AJOUT : Réception du profil de l'entreprise envoyé par le backend Spring Boot pour ne pas deviner les compétences
    profil_entreprise: str = Form("", description="Les données de l'entreprise (compétences, certifications, domaine d'expérience) au format JSON ou texte")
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
    # MODIFICATION : On transmet le profil_entreprise à la fonction appeler_llm_matrice
    # Cela permet à l'IA de se baser sur les données réelles et exactes de l'entreprise
    resultat = appeler_llm_matrice(texte_cdc, appel_offres_id, profil_entreprise)

    log.info(
        f"[IA] === Matrice terminée : "
        f"{len(resultat.lignes)} lignes, score={resultat.scoreConformite}% ==="
    )
    return resultat


@app.get("/health", summary="Vérification de l'état du service")
def health_check():
    """Endpoint de santé utilisé par le Gateway et Docker."""
    return {"status": "UP", "service": "tenderai-ia"}