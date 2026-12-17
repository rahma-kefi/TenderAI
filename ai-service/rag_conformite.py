"""
rag_conformite.py -- Matrice de conformité TenderAI avec un vrai RAG.

Pipeline (par appel d'offres) :
  1. INDEXATION : chaque document de l'entreprise (employé / projet / domaine) est converti en vecteur
     (multilingual-e5, préfixe « passage: »). L'index reste en cache tant que le corpus ne change pas
     (hash du contenu) : la première génération paie l'embedding, les suivantes non.
  2. RETRIEVAL  : pour chaque exigence, top-k par recherche HYBRIDE = similarité cosinus (dense)
     + recouvrement de mots-clés (lexical), fusionnés par Reciprocal Rank Fusion (RRF).
     Le lexical rattrape les identifiants exacts (« ISO 27001 », « PMP », « C++ ») que le dense peut manquer.
  3. GÉNÉRATION : le LLM juge les exigences UNIQUEMENT sur les documents retrouvés et cite ses preuves (ids).
     Garde-fous déterministes : ids cités validés contre ceux retrouvés ; CONFORME/PARTIEL sans preuve valide
     => NON_CONFORME ; niveau issu de l'extraction (pas du LLM) ; score calculé en Python (calculer_score).
"""
import asyncio
import hashlib
import logging
import os
import re
import threading
import unicodedata
from dataclasses import dataclass
from typing import Awaitable, Callable, Dict, List, Literal, Optional, Tuple

import numpy as np
from pydantic import BaseModel, Field

log = logging.getLogger("tenderai-ia.rag")

MODELE_EMBEDDING = os.getenv("EMBEDDING_MODEL", "intfloat/multilingual-e5-base")
TOP_K = int(os.getenv("RAG_TOP_K", "6"))
TAILLE_LOT_LLM = int(os.getenv("RAG_TAILLE_LOT", "10"))   # exigences par appel LLM
RRF_K = 60                                                # constante standard de la RRF

# Même correspondance que le prompt d'extraction : 1 = CRITIQUE ... 5 = FAIBLE
LIBELLE_NIVEAU = {1: "CRITIQUE", 2: "HAUTE", 3: "MOYENNE", 4: "BASSE", 5: "FAIBLE"}
CONFORMITES = ("CONFORME", "PARTIEL", "NON_CONFORME")


# --------------------------------------------------------------------------------------
# Modèles d'entrée
# --------------------------------------------------------------------------------------

class DocumentEntreprise(BaseModel):
    """Un élément de preuve de l'entreprise, déjà rédigé en texte par le backend Spring Boot."""
    id: str = Field(..., description="Identifiant unique dans la requête (ex. 'emp-3', 'proj-2')")
    type: Literal["employe", "projet", "domaine"]
    texte: str


class ExigenceEntree(BaseModel):
    """Une exigence déjà extraite (table exigence) -- on ne ré-extrait pas depuis le PDF."""
    libelle: str
    description: Optional[str] = None
    niveau: int = Field(3, ge=1, le=5, description="1 = CRITIQUE ... 5 = FAIBLE")
    type: Optional[str] = Field(None, description="PROFIL, TECHNOLOGIE ou CONFORMITE (indicatif)")

    def texte(self) -> str:
        return f"{self.libelle}. {self.description}" if self.description else self.libelle


# --------------------------------------------------------------------------------------
# Embeddings
# --------------------------------------------------------------------------------------

class EmbedderE5:
    """multilingual-e5 exige les préfixes « query: » / « passage: » ; vecteurs normalisés (cosinus = produit scalaire)."""

    def __init__(self, nom: str):
        try:
            from sentence_transformers import SentenceTransformer
        except ImportError as e:
            raise RuntimeError(
                "sentence-transformers n'est pas installé (pip install sentence-transformers)"
            ) from e
        log.info(f"[RAG] Chargement du modèle d'embedding {nom}...")
        self._modele = SentenceTransformer(nom)

    def _encoder(self, textes: List[str], prefixe: str) -> np.ndarray:
        vecteurs = self._modele.encode(
            [f"{prefixe}: {t}" for t in textes],
            normalize_embeddings=True,
            batch_size=32,
            show_progress_bar=False,
        )
        return np.asarray(vecteurs, dtype=np.float32)

    def passages(self, textes: List[str]) -> np.ndarray:
        return self._encoder(textes, "passage")

    def requetes(self, textes: List[str]) -> np.ndarray:
        return self._encoder(textes, "query")


_embedder = None
_verrou_embedder = threading.Lock()


def get_embedder():
    """Charge le modèle une seule fois (à appeler au démarrage pour éviter la latence de la 1re requête)."""
    global _embedder
    with _verrou_embedder:
        if _embedder is None:
            _embedder = EmbedderE5(MODELE_EMBEDDING)
        return _embedder


def set_embedder(embedder) -> None:
    """Injection d'un embedder (tests)."""
    global _embedder
    _embedder = embedder


# --------------------------------------------------------------------------------------
# Recherche lexicale (partie « mots-clés » de la recherche hybride)
# --------------------------------------------------------------------------------------

_STOP = {
    "de", "du", "la", "le", "un", "une", "et", "ou", "en", "au", "aux", "les", "des", "pour", "par", "sur",
    "dans", "avec", "est", "sont", "etre", "avoir", "que", "qui", "ce", "ces", "se", "sa", "son", "ses",
    "ne", "pas", "plus", "the", "of", "and", "to", "in", "for", "with",
    # mots génériques présents dans presque tous les documents / exigences
    "ans", "an", "annee", "experience", "competence", "niveau", "minimum", "exige", "requis", "doit",
    "devra", "entreprise",
}


def _tokens(texte: str) -> set:
    t = unicodedata.normalize("NFKD", texte.lower())
    t = "".join(c for c in t if not unicodedata.combining(c))
    resultat = set()
    for brut in re.findall(r"[a-z0-9]+(?:[+#]+)?", t):
        m = brut
        if len(m) > 3 and m.endswith("s") and not any(ch.isdigit() for ch in m):
            m = m[:-1]  # pluriel naïf : certifications -> certification
        if brut in _STOP or m in _STOP:
            continue
        if len(m) >= 2:
            resultat.add(m)
    return resultat


def _rangs(scores: np.ndarray) -> np.ndarray:
    """Rang 0-based de chaque élément (0 = meilleur score)."""
    ordre = np.argsort(-scores, kind="stable")
    rangs = np.empty(len(scores), dtype=np.int64)
    rangs[ordre] = np.arange(len(scores))
    return rangs


# --------------------------------------------------------------------------------------
# Index + retrieval hybride
# --------------------------------------------------------------------------------------

@dataclass
class Resultat:
    document: DocumentEntreprise
    score_dense: float      # cosinus (e5 : valeurs compressées autour de 0.7-0.9 -> pas de seuil absolu)
    score_lexical: float    # part des mots-clés de l'exigence retrouvés dans le document


class IndexEntreprise:
    def __init__(self, documents: List[DocumentEntreprise], embedder):
        self.documents = list(documents)
        self.embedder = embedder
        self._tokens_docs = [_tokens(d.texte) for d in self.documents]
        if self.documents:
            self.vecteurs = embedder.passages([d.texte for d in self.documents])
        else:
            self.vecteurs = np.zeros((0, 0), dtype=np.float32)

    def rechercher_lot(self, requetes: List[str], k: int = TOP_K) -> List[List[Resultat]]:
        if not self.documents or not requetes:
            return [[] for _ in requetes]
        dense = self.embedder.requetes(requetes) @ self.vecteurs.T   # (nb_requetes, nb_documents)
        sorties: List[List[Resultat]] = []
        for i, requete in enumerate(requetes):
            sd = dense[i]
            tq = _tokens(requete)
            sl = np.array([len(tq & td) / len(tq) if tq else 0.0 for td in self._tokens_docs])
            fusion = 1.0 / (RRF_K + _rangs(sd) + 1)
            avec_lexical = sl > 0
            if avec_lexical.any():
                fusion = fusion + np.where(avec_lexical, 1.0 / (RRF_K + _rangs(sl) + 1), 0.0)
            ordre = np.argsort(-fusion, kind="stable")[:k]
            sorties.append([Resultat(self.documents[j], float(sd[j]), float(sl[j])) for j in ordre])
        return sorties


_cache: Dict[str, object] = {"cle": None, "index": None}
_verrou_index = threading.Lock()


def _hash_corpus(documents: List[DocumentEntreprise]) -> str:
    h = hashlib.sha256()
    for d in documents:
        h.update(f"{d.id}\x1f{d.type}\x1f{d.texte}\x1e".encode("utf-8"))
    return h.hexdigest()


def obtenir_index(documents: List[DocumentEntreprise], embedder=None) -> Tuple[IndexEntreprise, bool]:
    """Retourne (index, depuis_le_cache). Ré-embedde uniquement si le corpus a changé."""
    emb = embedder or get_embedder()
    cle = f"{_hash_corpus(documents)}|{id(emb)}"
    with _verrou_index:
        if _cache["cle"] == cle:
            return _cache["index"], True
        index = IndexEntreprise(documents, emb)
        _cache["cle"], _cache["index"] = cle, index
        return index, False


# --------------------------------------------------------------------------------------
# Génération ancrée sur les documents retrouvés
# --------------------------------------------------------------------------------------

_SYSTEM = """Tu es un expert en qualification commerciale d'appels d'offres publics.
Pour chaque exigence, tu reçois des ÉLÉMENTS DE L'ENTREPRISE retrouvés par recherche sémantique (id + texte).
Évalue la conformité UNIQUEMENT à partir de ces éléments. Ne suppose jamais une capacité qui n'y est pas écrite.

Règles :
- CONFORME : les éléments couvrent entièrement l'exigence (compétence, expérience, certification, référence projet).
- PARTIEL : l'exigence n'est couverte qu'en partie (ex. expérience inférieure, technologie voisine, certification manquante).
- NON_CONFORME : aucun élément ne couvre l'exigence, y compris si la liste est vide ou hors-sujet.
- Les éléments retrouvés peuvent être hors-sujet : ignore-les.
- Si l'exigence porte sur UN profil réunissant plusieurs critères (ex. 5 ans d'expérience ET une certification),
  elle n'est CONFORME que si UN SEUL élément (un même employé) réunit tous ces critères.

Réponds UNIQUEMENT par un JSON de cette forme, sans aucun texte autour :
{"lignes": [{"index": 1, "conformite": "CONFORME", "preuves_ids": ["emp-3"], "commentaire": "..."}]}
- une ligne par exigence, index = numéro de l'exigence ;
- preuves_ids : uniquement des ids listés pour CETTE exigence ([] si NON_CONFORME) ;
- commentaire : 1 à 2 phrases factuelles ; pour PARTIEL / NON_CONFORME, indique ce qui manque."""


def _message_humain(lot: List[Tuple[ExigenceEntree, List[Resultat]]]) -> str:
    blocs = []
    for n, (exigence, resultats) in enumerate(lot, start=1):
        etiquette = f"[{exigence.type}] " if exigence.type else ""
        entete = f"Exigence {n} {etiquette}(niveau {LIBELLE_NIVEAU[exigence.niveau]}) : {exigence.texte()}"
        if resultats:
            elements = "\n".join(f"  - [{r.document.id}] {r.document.texte}" for r in resultats)
        else:
            elements = "  (aucun élément retrouvé)"
        blocs.append(f"{entete}\nÉléments de l'entreprise retrouvés :\n{elements}")
    return "\n\n".join(blocs) + "\n\nRetourne le JSON."


def _valider_lot(data: dict, nb_exigences: int) -> None:
    """Lève ValueError si la réponse du LLM est inexploitable -> le fallback essaie le modèle suivant."""
    lignes = data.get("lignes") if isinstance(data, dict) else None
    if not isinstance(lignes, list):
        raise ValueError("Clé 'lignes' absente ou invalide")
    vus = set()
    for ligne in lignes:
        idx = ligne.get("index")
        if not isinstance(idx, int) or not 1 <= idx <= nb_exigences:
            raise ValueError(f"index invalide : {idx!r}")
        if ligne.get("conformite") not in CONFORMITES:
            raise ValueError(f"conformite invalide : {ligne.get('conformite')!r}")
        vus.add(idx)
    manquants = sorted(set(range(1, nb_exigences + 1)) - vus)
    if manquants:
        raise ValueError(f"Exigences non évaluées : {manquants}")


def _abreger(texte: str, n: int = 300) -> str:
    return texte if len(texte) <= n else texte[: n - 1] + "…"


def _assembler_ligne(exigence: ExigenceEntree, resultats: List[Resultat], evaluation: dict) -> dict:
    """Construit la ligne de matrice ; tout ce qui n'est pas un jugement catégoriel vient de données déterministes."""
    retrouves = {r.document.id: r.document for r in resultats}
    brut = evaluation.get("preuves_ids")
    cites: List[str] = []
    if isinstance(brut, list):
        for i in brut:
            i = str(i)
            if i in retrouves and i not in cites:     # on rejette tout id inventé ou hors retrieval
                cites.append(i)

    conformite = evaluation["conformite"]
    commentaire = (evaluation.get("commentaire") or "").strip()
    if conformite != "NON_CONFORME" and not cites:
        conformite = "NON_CONFORME"
        commentaire = f"{commentaire} [Rétrogradé : aucune preuve valide citée.]".strip()

    preuve = (
        " | ".join(_abreger(retrouves[i].texte) for i in cites)
        if cites else "Aucun élément du profil de l'entreprise ne couvre cette exigence."
    )
    return {
        "exigence": exigence.texte(),
        "niveau": LIBELLE_NIVEAU[exigence.niveau],
        "conformite": conformite,
        "preuve": preuve,
        "commentaire": commentaire or "—",
    }


# invoquer(messages, valider) -> dict JSON déjà validé (boucle de fallback multi-modèles, définie dans main.py)
Invoquer = Callable[[list, Optional[Callable[[dict], None]]], Awaitable[dict]]


async def generer_lignes(
    exigences: List[ExigenceEntree],
    documents: List[DocumentEntreprise],
    invoquer: Invoquer,
    embedder=None,
    k: int = TOP_K,
    taille_lot: int = TAILLE_LOT_LLM,
) -> List[dict]:
    """Retourne une ligne de matrice par exigence (dicts compatibles avec LigneMatrice)."""
    if not exigences:
        return []

    if not documents:
        log.warning("[RAG] Profil entreprise vide : toutes les exigences sont NON_CONFORME (aucun appel LLM).")
        return [_assembler_ligne(e, [], {"conformite": "NON_CONFORME", "commentaire": "Profil de l'entreprise vide."})
                for e in exigences]

    # Embedding = calcul CPU bloquant : hors de la boucle d'événements
    index, depuis_cache = await asyncio.to_thread(obtenir_index, documents, embedder)
    log.info(f"[RAG] Index de {len(documents)} documents ({'cache' if depuis_cache else 'recalculé'})")
    resultats = await asyncio.to_thread(index.rechercher_lot, [e.texte() for e in exigences], k)

    lignes: List[dict] = []
    for debut in range(0, len(exigences), taille_lot):   # séquentiel : ménage les limites de débit OpenRouter
        lot = list(zip(exigences[debut:debut + taille_lot], resultats[debut:debut + taille_lot]))
        messages = [("system", _SYSTEM), ("human", _message_humain(lot))]
        data = await invoquer(messages, lambda d, n=len(lot): _valider_lot(d, n))
        par_index = {l["index"]: l for l in data["lignes"]}
        for n, (exigence, res) in enumerate(lot, start=1):
            lignes.append(_assembler_ligne(exigence, res, par_index[n]))
    return lignes


# --------------------------------------------------------------------------------------
# Évaluation du retrieval (à lancer sur 20-30 exigences annotées à la main)
# --------------------------------------------------------------------------------------

def evaluer_retrieval(index: IndexEntreprise, jeu_annote: List[dict], k_values=(1, 3, 6)) -> dict:
    """
    jeu_annote : [{"exigence": "texte", "attendus": ["emp-3", "proj-1"]}, ...]
    Retourne {k: {"recall": ..., "hit_rate": ..., "n": ...}}
      recall   = part des documents attendus présents dans le top-k
      hit_rate = part des exigences dont au moins un document attendu est dans le top-k
    """
    jeu = [j for j in jeu_annote if j.get("attendus")]
    if not jeu:
        return {}
    resultats = index.rechercher_lot([j["exigence"] for j in jeu], max(k_values))
    sortie = {}
    for k in k_values:
        recalls, hits = [], []
        for j, res in zip(jeu, resultats):
            top = {r.document.id for r in res[:k]}
            attendus = set(j["attendus"])
            recalls.append(len(attendus & top) / len(attendus))
            hits.append(1.0 if attendus & top else 0.0)
        sortie[k] = {"recall": round(sum(recalls) / len(recalls), 3),
                     "hit_rate": round(sum(hits) / len(hits), 3),
                     "n": len(jeu)}
    return sortie