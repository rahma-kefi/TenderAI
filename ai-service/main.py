from fastapi import FastAPI
from pydantic import BaseModel, Field
from typing import List, Optional

app = FastAPI(title="TenderAI - Service IA")

class ExigenceExtraiteDto(BaseModel):
    codeTypeExigence: str          # PROFIL | TECHNOLOGIE | CONFORMITE
    libelle: str
    description: Optional[str] = None
    valeurNiveau: int              # 1 (Critique) a 5 (Faible)
    pageSource: Optional[int] = None

class JalonExtraitDto(BaseModel):
    libelle: str
    datePrevue: Optional[str] = Field(None, description="La date au format exact dd/mm/yyyy (ex: 25/12/2024)")
    pageSource: Optional[int] = None

class ExtractionIaResponse(BaseModel):
    appelOffresId: int
    exigencesExtraites: List[ExigenceExtraiteDto] = []
    jalonsExtraits: List[JalonExtraitDto] = []

@app.post("/extract/{appel_offres_id}", response_model=ExtractionIaResponse)
def extraire(appel_offres_id: int):
    # TODO Sprint 2 : brancher LangChain / PyMuPDF ici
    return ExtractionIaResponse(appelOffresId=appel_offres_id)