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
    description="Service d'extraction automatique d'exigences et jalons depuis un cahier des charges PDF.",
    version="2.0.0"
)

OPENROUTER_API_KEY = os.getenv("OPENROUTER_API_KEY")

llm = ChatOpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=OPENROUTER_API_KEY,
    model="inclusionai/ling-3.0-flash:free",
    temperature=0,
    max_tokens=16384,
)

# ─── Modèles Pydantic ────────────────────────────────────────────────────────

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

    # 1. Cherche un bloc ```json ... ``` (certains modèles enveloppent le JSON)
    match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", contenu, re.DOTALL)
    if match:
        json_str = match.group(1)
    else:
        # 2. Cherche le premier { ... } de haut niveau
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


@app.get("/health", summary="Vérification de l'état du service")
def health_check():
    """Endpoint de santé utilisé par le Gateway et Docker."""
    return {"status": "UP", "service": "tenderai-ia"}
