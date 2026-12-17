"""Tests sans réseau : faux embedder (hashing de mots) + faux LLM. Valident la logique, pas la qualité d'e5."""
import asyncio
import json
import re

import numpy as np
import pytest

import rag_conformite as rag


# ---------- faux embedder déterministe : sac de mots haché, normalisé ----------
class FauxEmbedder:
    DIM = 256

    def _vec(self, texte):
        v = np.zeros(self.DIM, dtype=np.float32)
        for t in rag._tokens(texte) | set(re.findall(r"[a-zà-ÿ0-9+#]+", texte.lower())):
            v[hash(t) % self.DIM] += 1.0
        n = np.linalg.norm(v)
        return v / n if n else v

    def passages(self, textes):
        return np.stack([self._vec(t) for t in textes])

    requetes = passages


DOCS = [
    rag.DocumentEntreprise(id="emp-1", type="employe", texte="Employé — poste : Chef de projet ; expérience : 8 ans ; compétences : Gestion de projet (niv 5/5), Agile (niv 4/5) ; certifications valides : PMP - PMI"),
    rag.DocumentEntreprise(id="emp-2", type="employe", texte="Employé — poste : Développeur ; expérience : 3 ans ; compétences : Java (niv 4/5), Spring Boot (niv 4/5), Angular (niv 3/5) ; certifications valides : aucune"),
    rag.DocumentEntreprise(id="emp-3", type="employe", texte="Employé — poste : Ingénieur sécurité ; expérience : 6 ans ; compétences : Cybersécurité (niv 5/5) ; certifications valides : ISO 27001 Lead Implementer - PECB"),
    rag.DocumentEntreprise(id="emp-4", type="employe", texte="Employé — poste : Chef de projet ; expérience : 2 ans ; compétences : Agile (niv 2/5) ; certifications valides : aucune"),
    rag.DocumentEntreprise(id="proj-1", type="projet", texte="Projet : Plateforme e-gouvernement ; domaine : Développement web ; description : portail citoyen ; équipe : 5 personnes ; compétences : Java, Angular, PostgreSQL"),
    rag.DocumentEntreprise(id="dom-1", type="domaine", texte="Domaine d'expertise : Développement logiciel ; 10 ans d'expérience ; projets : 12"),
]


@pytest.fixture(autouse=True)
def _reset_cache():
    rag._cache.update(cle=None, index=None)
    yield


def index():
    return rag.IndexEntreprise(DOCS, FauxEmbedder())


# ---------- retrieval ----------
def test_retrieval_hybride_retrouve_les_identifiants_exacts():
    res = index().rechercher_lot(["Certification ISO 27001 exigée"], k=2)[0]
    assert res[0].document.id == "emp-3"


def test_retrieval_pmp():
    res = index().rechercher_lot(["Chef de projet certifié PMP"], k=2)[0]
    assert res[0].document.id == "emp-1"


def test_top_k_et_lot_vide():
    assert len(index().rechercher_lot(["Java"], k=3)[0]) == 3
    assert rag.IndexEntreprise([], FauxEmbedder()).rechercher_lot(["x"]) == [[]]


def test_evaluation_retrieval():
    jeu = [
        {"exigence": "Certification ISO 27001", "attendus": ["emp-3"]},
        {"exigence": "Chef de projet PMP", "attendus": ["emp-1"]},
        {"exigence": "Sans annotation", "attendus": []},
    ]
    m = rag.evaluer_retrieval(index(), jeu, k_values=(1, 3))
    assert m[1]["hit_rate"] == 1.0 and m[3]["recall"] == 1.0 and m[1]["n"] == 2


def test_cache_d_index():
    emb = FauxEmbedder()
    _, c1 = rag.obtenir_index(DOCS, emb)
    _, c2 = rag.obtenir_index(DOCS, emb)
    _, c3 = rag.obtenir_index(DOCS[:3], emb)
    assert (c1, c2, c3) == (False, True, False)


# ---------- validation / garde-fous ----------
def test_valider_lot():
    ok = {"lignes": [{"index": 1, "conformite": "CONFORME"}, {"index": 2, "conformite": "PARTIEL"}]}
    rag._valider_lot(ok, 2)
    for mauvais in (
        {"lignes": [{"index": 1, "conformite": "CONFORME"}]},                      # exigence manquante
        {"lignes": [{"index": 3, "conformite": "CONFORME"}]},                      # index hors plage
        {"lignes": [{"index": 1, "conformite": "OUI"}]},                           # valeur invalide
        {"pas_lignes": []},
    ):
        with pytest.raises(ValueError):
            rag._valider_lot(mauvais, 2)


def test_id_invente_et_conforme_sans_preuve_retrograde():
    exi = rag.ExigenceEntree(libelle="ISO 27001", niveau=1)
    res = index().rechercher_lot([exi.texte()], k=2)[0]
    ligne = rag._assembler_ligne(exi, res, {"conformite": "CONFORME", "preuves_ids": ["emp-999"], "commentaire": "ok"})
    assert ligne["conformite"] == "NON_CONFORME" and "Rétrogradé" in ligne["commentaire"]
    assert ligne["niveau"] == "CRITIQUE"
    ligne2 = rag._assembler_ligne(exi, res, {"conformite": "CONFORME", "preuves_ids": ["emp-3", "emp-3", "emp-999"], "commentaire": "ok"})
    assert ligne2["conformite"] == "CONFORME" and ligne2["preuve"].count("ISO 27001") == 1


# ---------- orchestration ----------
def faux_invoquer_factory(appels):
    async def invoquer(messages, valider):
        appels.append(messages)
        humain = messages[1][1]
        lignes = []
        for m in re.finditer(r"Exigence (\d+) .*?\n.*?:\n((?:  - .*\n?|  \(aucun.*\n?)+)", humain):
            n, bloc = int(m.group(1)), m.group(2)
            ids = re.findall(r"\[([a-z]+-\d+)\]", bloc)
            lignes.append({"index": n, "conformite": "CONFORME" if ids else "NON_CONFORME",
                           "preuves_ids": ids[:1], "commentaire": "faux"})
        data = {"lignes": lignes}
        valider(data)
        return data
    return invoquer


def test_generer_lignes_decoupage_en_lots_et_ordre():
    exigences = [rag.ExigenceEntree(libelle=f"Exigence Java numéro {i}", niveau=(i % 5) + 1) for i in range(23)]
    appels = []
    lignes = asyncio.run(rag.generer_lignes(exigences, DOCS, faux_invoquer_factory(appels),
                                            embedder=FauxEmbedder(), taille_lot=10))
    assert len(appels) == 3                      # 10 + 10 + 3
    assert len(lignes) == 23
    assert [l["niveau"] for l in lignes[:5]] == ["CRITIQUE", "HAUTE", "MOYENNE", "BASSE", "FAIBLE"]
    assert all(l["conformite"] == "CONFORME" for l in lignes)


def test_profil_vide_sans_appel_llm():
    appels = []
    lignes = asyncio.run(rag.generer_lignes([rag.ExigenceEntree(libelle="x")], [], faux_invoquer_factory(appels)))
    assert appels == [] and lignes[0]["conformite"] == "NON_CONFORME"


# ---------- endpoint complet (main.py) ----------
def test_endpoint_matrice_rag(monkeypatch):
    from fastapi.testclient import TestClient
    import main

    rag.set_embedder(FauxEmbedder())

    class FauxLLM:
        def __init__(self, modele): self.modele = modele
        async def ainvoke(self, messages):
            if self.modele == MODELES[0]:
                raise RuntimeError("429 rate limit")        # 1er modèle en échec -> fallback
            humain = messages[1][1]
            lignes = []
            for m in re.finditer(r"Exigence (\d+) ", humain):
                n = int(m.group(1))
                bloc = humain.split(f"Exigence {n} ")[1].split("\n\nExigence")[0]
                ids = re.findall(r"\[([a-z]+-\d+)\]", bloc)
                lignes.append({"index": n, "conformite": "CONFORME" if n == 1 else "PARTIEL",
                               "preuves_ids": ids[:1], "commentaire": "c"})
            return type("R", (), {"content": "```json\n" + json.dumps({"lignes": lignes}) + "\n```"})()

    MODELES = main.MODELES_FALLBACK_SECOURS
    monkeypatch.setattr(main, "creer_llm", lambda modele: FauxLLM(modele))

    payload = {
        "appel_offres_id": 42,
        "exigences": [
            {"libelle": "Certification ISO 27001", "niveau": 1, "type": "CONFORMITE"},
            {"libelle": "Développeur Java Spring Boot", "description": "3 ans minimum", "niveau": 3},
        ],
        "documents_entreprise": [d.model_dump() for d in DOCS],
    }
    with TestClient(main.app) as client:
        r = client.post("/matrice-conformite-rag", json=payload)
        assert r.status_code == 200, r.text
        body = r.json()
        # CRITIQUE(5) conforme (100%) + MOYENNE(3) partiel (50%) -> (5*1 + 3*0.5) / 8 = 81 %
        assert body["appelOffresId"] == 42 and body["scoreConformite"] == 81
        assert [l["niveau"] for l in body["lignes"]] == ["CRITIQUE", "MOYENNE"]
        assert "ISO 27001" in body["lignes"][0]["preuve"]
        # l'ancien endpoint et /health restent intacts
        assert client.get("/health").json()["status"] == "UP"