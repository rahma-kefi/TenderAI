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

llm = ChatOpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=OPENROUTER_API_KEY,
    model="nvidia/nemotron-3-ultra-550b-a55b:free",
    temperature=0,
    max_tokens=16384,
)

# ─── Modèles Pydantic — Extraction classique ─────────────────────────────────

class ExigenceExtraiteDto(BaseModel):
    type: str = Field(..., description="Code du type d'exigence : PROFIL, TECHNOLOGIE ou CONFORMITE")
    libelle: str = Field(..., description="Titre court et précis de l'exigence")
    description: Optional[str] = Field(None, description="Détail ou contexte supplémentaire (optionnel)")
    niveau: int = Field(..., ge=1, le=5, description="Niveau de priorité de 1 (Critique) à 5 (Faible)")
    page_source: int = Field(..., description="Numéro de la page du PDF source")


class JalonExtraitDto(BaseModel):
    libelle: str = Field(..., description="Intitulé du jalon (ex: Remise des offres)")
    date_prevue: str = Field(..., description="Date au format dd/MM/yyyy (ex: 25/12/2024)")
    page_source: int = Field(..., description="Numéro de la page du PDF source")


class ExtractionIaResponse(BaseModel):
    appelOffresId: int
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
    """Appelle le LLM pour extraire les exigences et jalons du cahier des charges."""
    prompt = ChatPromptTemplate.from_messages([
        ("system", """Tu es un expert en appels d'offres publics et en ingénierie des exigences.
Ta mission est d'analyser un cahier des charges et d'en extraire des informations structurées.

Tu dois retourner UNIQUEMENT un objet JSON valide, sans aucun texte avant ou après.
Le JSON doit respecter EXACTEMENT ce schéma :

{{
  "appelOffresId": <id fourni>,
  "exigencesExtraites": [
    {{
      "type": "PROFIL" | "TECHNOLOGIE" | "CONFORMITE",
      "libelle": "Titre court de l'exigence (max 120 caractères)",
      "description": "Détail optionnel ou null",
      "niveau": 1 à 5 (1=Critique, 2=Haute, 3=Moyenne, 4=Basse, 5=Faible),
      "page_source": numéro de page entier
    }}
  ],
  "jalonsExtraits": [
    {{
      "libelle": "Intitulé du jalon",
      "date_prevue": "dd/MM/yyyy",
      "page_source": numéro de page entier
    }}
  ]
}}

Règles importantes :
- Les types d'exigence valides sont UNIQUEMENT : PROFIL, TECHNOLOGIE, CONFORMITE
- PROFIL    : concerne les profils humains requis (compétences, certifications, expériences)
- TECHNOLOGIE : concerne les technologies, outils, langages, frameworks demandés
- CONFORMITE  : concerne les normes, réglementations, standards, contraintes légales
- Les jalons sont des dates ou échéances clés du projet
- Sois exhaustif : extrait TOUTES les exigences pertinentes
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
    reponse_brute = llm.invoke(messages)
    contenu = reponse_brute.content
    log.info(f"[IA] Réponse brute reçue ({len(contenu)} caractères)")

    # Cherche un bloc ```json ... ``` (certains modèles enveloppent le JSON)
    match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", contenu, re.DOTALL)
    if match:
        json_str = match.group(1)
    else:
        # Cherche le premier { ... } de haut niveau
        match = re.search(r"\{.*\}", contenu, re.DOTALL)
        if not match:
            log.error(f"[IA] Réponse LLM invalide (pas de JSON trouvé) : {contenu[:500]}")
            raise HTTPException(
                status_code=500,
                detail="Le service IA n'a pas retourné un JSON valide. Vérifiez les logs."
            )
        json_str = match.group(0)

    try:
        data = json.loads(json_str)
        return ExtractionIaResponse(**data)
    except (json.JSONDecodeError, Exception) as e:
        log.error(f"[IA] Erreur de parsing JSON : {e}\nJSON reçu : {json_str[:500]}")
        raise HTTPException(
            status_code=500,
            detail=f"Erreur de parsing de la réponse IA : {e}"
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

Tu dois retourner UNIQUEMENT un objet JSON valide, sans aucun texte avant ou après.
Le JSON doit respecter EXACTEMENT ce schéma :

{{
  "appelOffresId": <id fourni>,
  "scoreConformite": <entier 0-100, score pondéré calculé selon les règles ci-dessous>,
  "lignes": [
    {{
      "categorie": "PROFIL" | "TECHNOLOGIE" | "CONFORMITE",
      "libelle": "Intitulé court de l'exigence (max 150 caractères)",
      "niveau": "CRITIQUE" | "HAUTE" | "MOYENNE" | "BASSE" | "FAIBLE",
      "conformite": "OUI" | "PARTIEL" | "NON",
      "justification": "Explication concise (2-3 phrases) de la conformité ou non-conformité",
      "action_requise": "Action concrète à mener pour satisfaire cette exigence, ou 'Aucune.' si OUI",
      "page_source": <numéro de page entier>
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

    log.info(f"[IA] [Matrice] Envoi au LLM ({len(texte_cdc)} caractères)...")
    reponse_brute = llm.invoke(messages)
    contenu = reponse_brute.content
    log.info(f"[IA] [Matrice] Réponse brute reçue ({len(contenu)} caractères)")

    # Cherche un bloc ```json ... ``` (certains modèles enveloppent le JSON)
    match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", contenu, re.DOTALL)
    if match:
        json_str = match.group(1)
    else:
        # Cherche le premier { ... } de haut niveau
        match = re.search(r"\{.*\}", contenu, re.DOTALL)
        if not match:
            log.error(f"[IA] [Matrice] Pas de JSON trouvé : {contenu[:500]}")
            raise HTTPException(
                status_code=500,
                detail="Le service IA n'a pas retourné un JSON valide pour la matrice."
            )
        json_str = match.group(0)

    try:
        data = json.loads(json_str)
        return MatriceConformiteResponse(**data)
    except (json.JSONDecodeError, Exception) as e:
        log.error(f"[IA] [Matrice] Erreur de parsing JSON : {e}\nJSON reçu : {json_str[:500]}")
        raise HTTPException(
            status_code=500,
            detail=f"Erreur de parsing de la matrice IA : {e}"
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
