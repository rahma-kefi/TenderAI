"""
extraction_blocs.py -- Extraction par blocs pour les longs cahiers des charges.

Problème : /extract n'envoyait au LLM que les 60 000 premiers caractères du document ; tout le reste était ignoré
(par exemple 22 % d'un document de 39 pages).

Solution :
  1. Texte <= SEUIL_BLOC_UNIQUE : rien ne change, un seul appel (comportement d'origine).
  2. Texte plus long : découpage en blocs (par pages, en conservant les marqueurs « --- PAGE N --- ») avec un
     chevauchement d'une page entre deux blocs, pour qu'une exigence à cheval sur deux pages ne soit pas coupée.
  3. Un appel au LLM par bloc, puis fusion : les doublons dus au chevauchement sont supprimés de façon prudente
     (même type, pages voisines, mêmes nombres, libellés très proches), les lots sont regroupés.

Ce module n'utilise que la bibliothèque standard : il ne dépend ni de FastAPI ni du LLM.
"""
import difflib
import logging
import os
import re
import unicodedata
from typing import Dict, List, Optional

log = logging.getLogger("tenderai-ia.blocs")

SEUIL_BLOC_UNIQUE = int(os.getenv("EXTRACTION_SEUIL_UNIQUE", "60000"))   # au-dessus : extraction par blocs
TAILLE_BLOC = int(os.getenv("EXTRACTION_TAILLE_BLOC", "45000"))          # taille maximale d'un bloc (caractères)
CHEVAUCHEMENT = int(os.getenv("EXTRACTION_CHEVAUCHEMENT", "4000"))       # une page n'est répétée que si elle est plus courte
SEUIL_SIMILARITE = 0.85                                                  # proximité minimale de deux libellés pour être des doublons
TAILLE_MAX_LLM = 60000                                                   # limite historique de appeler_llm (texte_cdc[:60000])

_MARQUEUR = re.compile(r"\n\n--- PAGE (\d+) ---\n")


# --------------------------------------------------------------------------------------
# Découpage en blocs
# --------------------------------------------------------------------------------------

def _couper_long(unite: str, taille_max: int) -> List[str]:
    """Coupe une unité (page ou paragraphe) trop longue ; chaque morceau reprend le marqueur de page d'origine."""
    if len(unite) <= taille_max:
        return [unite]
    m = _MARQUEUR.match(unite)
    entete = m.group(0) if m else ""
    corps = unite[len(entete):]
    limite = max(taille_max - len(entete), 500)

    lignes: List[str] = []
    for ligne in corps.splitlines(keepends=True):
        while len(ligne) > limite:               # ligne géante : coupe dure
            lignes.append(ligne[:limite])
            ligne = ligne[limite:]
        lignes.append(ligne)

    parties: List[str] = []
    courant = ""
    for ligne in lignes:
        if courant and len(courant) + len(ligne) > limite:
            parties.append(courant)
            courant = ""
        courant += ligne
    if courant:
        parties.append(courant)
    return [entete + p for p in parties]


def _unites(texte: str, taille_max: int):
    """Retourne (unités, par_pages). Les unités sont les pages (marqueurs « --- PAGE N --- ») dès qu'il y a au moins
    un marqueur ; sinon (Word, texte brut), ce sont les lignes."""
    par_pages = bool(_MARQUEUR.search(texte))
    if par_pages:
        morceaux = [m for m in re.split(r"(?=\n\n--- PAGE \d+ ---\n)", texte) if m]
    else:
        morceaux = [m for m in re.split(r"(?<=\n)", texte) if m]
    unites: List[str] = []
    for m in morceaux:
        unites.extend(_couper_long(m, taille_max))
    return unites, par_pages


def _reprise(courant: List[str], chevauchement: int, par_pages: bool) -> List[str]:
    """Unités de fin de bloc reprises au début du bloc suivant.
    Par pages : la dernière page, si elle est assez courte. Sinon : les dernières lignes, jusqu'à `chevauchement` caractères."""
    if par_pages:
        return [courant[-1]] if len(courant[-1]) <= chevauchement else []
    reprise: List[str] = []
    total = 0
    for u in reversed(courant):
        if total + len(u) > chevauchement:
            break
        reprise.insert(0, u)
        total += len(u)
    return reprise


def decouper_en_blocs(texte: str, taille_max: Optional[int] = None, chevauchement: Optional[int] = None) -> List[str]:
    """Découpe le texte en blocs d'au plus `taille_max` caractères, sans jamais couper une page en deux
    (sauf page plus longue qu'un bloc). La fin d'un bloc est reprise au début du suivant (`chevauchement`)."""
    taille_max = TAILLE_BLOC if taille_max is None else taille_max
    chevauchement = CHEVAUCHEMENT if chevauchement is None else chevauchement
    taille_max = min(max(taille_max, 2000), TAILLE_MAX_LLM)    # appeler_llm tronque à 60 000 : on reste en dessous

    if len(texte) <= taille_max:
        return [texte]

    unites, par_pages = _unites(texte, taille_max)
    blocs: List[str] = []
    courant: List[str] = []
    taille = 0
    for unite in unites:
        if courant and taille + len(unite) > taille_max:
            blocs.append("".join(courant))
            reprise = _reprise(courant, chevauchement, par_pages)
            if sum(len(u) for u in reprise) + len(unite) > taille_max:
                reprise = []
            courant = list(reprise)
            taille = sum(len(u) for u in courant)
        courant.append(unite)
        taille += len(unite)
    if courant:
        blocs.append("".join(courant))
    return blocs


# --------------------------------------------------------------------------------------
# Fusion des résultats de plusieurs blocs
# --------------------------------------------------------------------------------------

def _norm(texte: Optional[str]) -> str:
    t = unicodedata.normalize("NFKD", (texte or "").lower())
    t = "".join(c for c in t if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]+", " ", t).strip()


def _similaires(a: str, b: str) -> bool:
    """a et b sont déjà normalisés. Prudent : des nombres différents (« niveau 1 » / « niveau 2 ») ne fusionnent jamais."""
    if not a or not b:
        return False
    if a == b:
        return True
    if re.findall(r"\d+", a) != re.findall(r"\d+", b):
        return False
    court, long_ = sorted((a, b), key=len)
    if len(court) >= 20 and court in long_ and len(court) / len(long_) >= 0.8:
        return True
    return difflib.SequenceMatcher(None, a, b).ratio() >= SEUIL_SIMILARITE


def _pages_proches(p1, p2) -> bool:
    if p1 is None or p2 is None:
        return True
    return abs(p1 - p2) <= 1


def _doublon_exigence(a: Dict, b: Dict) -> bool:
    return (
        _norm(a.get("type")) == _norm(b.get("type"))
        and _pages_proches(a.get("page_source"), b.get("page_source"))
        and _similaires(_norm(a.get("libelle")), _norm(b.get("libelle")))
    )


def _doublon_jalon(a: Dict, b: Dict) -> bool:
    da, db = _norm(a.get("date_prevue")), _norm(b.get("date_prevue"))
    return (
        (not da or not db or da == db)
        and _pages_proches(a.get("page_source"), b.get("page_source"))
        and _similaires(_norm(a.get("libelle")), _norm(b.get("libelle")))
    )


def fusionner_extractions(resultats: List[Dict], appel_offres_id: int) -> Dict:
    """
    Fusionne les résultats de plusieurs blocs (dicts au format ExtractionIaResponse).
    - Exigences et jalons : un élément n'est comparé qu'aux éléments des blocs PRÉCÉDENTS (les doublons viennent
      du chevauchement) ; deux éléments d'un même bloc ne sont jamais fusionnés.
    - En cas de doublon : on garde le niveau le plus critique, la description la plus longue, la page la plus basse.
    - Lots : regroupés par numéro ; un lot sans aucune exigence est supprimé (règle déjà imposée par le prompt).
    """
    exigences: List[Dict] = []
    jalons: List[Dict] = []
    lots: Dict[str, Dict] = {}
    total_exigences = total_jalons = 0

    for num_bloc, r in enumerate(resultats):
        for lot in r.get("lotsExtraits", []) or []:
            cle = _norm(lot.get("numero"))
            if not cle:
                continue
            if cle not in lots:
                lots[cle] = dict(lot)
                continue
            existant = lots[cle]
            for champ, choisir in (("page_debut", min), ("page_fin", max)):
                valeurs = [v for v in (existant.get(champ), lot.get(champ)) if v is not None]
                existant[champ] = choisir(valeurs) if valeurs else None
            if not existant.get("intitule") and lot.get("intitule"):
                existant["intitule"] = lot["intitule"]

        for e in r.get("exigencesExtraites", []) or []:
            total_exigences += 1
            e = dict(e)
            e["_bloc"] = num_bloc
            doublon = next((x for x in exigences if x["_bloc"] < num_bloc and _doublon_exigence(x, e)), None)
            if doublon is None:
                exigences.append(e)
                continue
            doublon["niveau"] = min(doublon["niveau"], e["niveau"])
            if len(e.get("description") or "") > len(doublon.get("description") or ""):
                doublon["description"] = e["description"]
            doublon["page_source"] = min(doublon["page_source"], e["page_source"])

        for j in r.get("jalonsExtraits", []) or []:
            total_jalons += 1
            j = dict(j)
            j["_bloc"] = num_bloc
            doublon = next((x for x in jalons if x["_bloc"] < num_bloc and _doublon_jalon(x, j)), None)
            if doublon is None:
                jalons.append(j)
                continue
            if not doublon.get("date_prevue") and j.get("date_prevue"):
                doublon["date_prevue"] = j["date_prevue"]
            doublon["page_source"] = min(doublon["page_source"], j["page_source"])

    # Lots : forme canonique du numéro dans les exigences ; suppression des lots sans exigence
    utilises = set()
    for e in exigences:
        cle = _norm(e.get("numero_lot"))
        if cle in lots:
            e["numero_lot"] = lots[cle]["numero"]
            utilises.add(cle)
    lots_finaux = [l for cle, l in lots.items() if cle in utilises]

    for element in exigences + jalons:
        element.pop("_bloc", None)

    log.info(
        f"[IA] Fusion de {len(resultats)} blocs : {total_exigences} exigences -> {len(exigences)} après dédoublonnage, "
        f"{total_jalons} jalons -> {len(jalons)}, {len(lots_finaux)} lots"
    )
    return {
        "appelOffresId": appel_offres_id,
        "lotsExtraits": lots_finaux,
        "exigencesExtraites": exigences,
        "jalonsExtraits": jalons,
    }