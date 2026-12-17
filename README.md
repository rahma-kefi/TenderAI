# TenderAI

Plateforme intelligente d'analyse de documents de marchés publics par intelligence artificielle.

> **Mise à jour (décembre 2026) : la matrice de conformité utilise un RAG** (génération augmentée par recherche).
> Voir [RAG pour la matrice de conformité](#rag-pour-la-matrice-de-conformité).

---

## Fonctionnalités principales

- **Extraction des exigences et des jalons** depuis un cahier des charges (PDF, Word, images avec OCR), avec un LLM.
- **Validation des exigences** par un utilisateur (statuts : en attente, validée, rejetée).
- **Matrice de conformité** : pour chaque exigence, l'entreprise est-elle CONFORME, PARTIEL ou NON_CONFORME ? Un score global est pondéré par le niveau de criticité (CRITIQUE = 5, HAUTE = 4, MOYENNE = 3, BASSE = 2, FAIBLE = 1). Export Excel.
- **Sécurité** : authentification Keycloak (JWT), contrôle d'accès par rôles, journal d'audit.

---

## Ce qui a changé dans cette version

| Domaine | Modification |
|---|---|
| Service IA | Nouveau module `rag_conformite.py` et nouvel endpoint `POST /matrice-conformite-rag`. L'ancien endpoint `/matrice-conformite` est conservé pour pouvoir comparer. |
| Service IA | Le modèle d'embedding est chargé une seule fois au démarrage. Appels au LLM asynchrones, avec repli automatique sur un autre modèle en cas d'échec. |
| Backend | `MatriceConformiteService` envoie les exigences déjà extraites (au lieu de ré-extraire depuis le PDF) et des documents texte décrivant l'entreprise (un par employé, projet et domaine). Un interrupteur de configuration choisit l'ancien ou le nouveau chemin. |
| Service IA | **Extraction par blocs** (`extraction_blocs.py`) : un cahier des charges de plus de 60 000 caractères est découpé en blocs de pages avec chevauchement, chaque bloc est analysé, puis les résultats sont fusionnés et dédoublonnés. Auparavant, tout ce qui dépassait 60 000 caractères était ignoré. Les documents plus courts sont traités comme avant (un seul appel). |
| Qualité | 31 tests automatisés et un script d'évaluation du retrieval (`evaluer_rag.py`). |
| Configuration | Nouvelles variables d'environnement (voir [Configuration](#configuration)). |

Le format de réponse de la matrice est inchangé : le frontend et l'export Excel n'ont pas été modifiés.

### Statut

| Élément | État |
|---|---|
| Implémentation du RAG (service IA et backend) | Fait |
| Tests automatisés (embedder et LLM simulés) | Fait : 31 tests (RAG et extraction par blocs) |
| Extraction par blocs des longs documents | Implémentée et testée avec un LLM simulé ; à valider sur de vrais documents |
| Appel réel du service IA seul, avec le vrai modèle d'embedding et un vrai LLM | Fait, sur un jeu de données minimal |
| Validation de bout en bout sur de vrais cahiers des charges | En cours |
| Mesure de la qualité du retrieval (recall@k, hit rate) | À faire : aucun résultat chiffré pour l'instant |
| Image Docker du service IA avec les dépendances du RAG | À faire (voir [Feuille de route](#feuille-de-route)) |

---

## Architecture

```
  Navigateur  →  API Gateway (port 8080)
          ┌────────────┴────────────┐
    Auth Service              Backend Spring Boot
    (port 8083)               (port 8082)
          │                        │
       Keycloak              PostgreSQL + Service IA
      (port 8081)                (port 8000)
                                   └─ RAG : embeddings + recherche hybride + LLM

                  Frontend Angular
               (Servi via l'API Gateway)
```

| Service              | Description                         | Port |
|----------------------|-------------------------------------|------|
| `tenderai-frontend`  | Interface Angular (via Nginx)       | 4200 (également via 8080) |
| `tenderai-gateway`   | Point d'entrée API & Frontend       | 8080 |
| `tenderai-backend`   | Logique métier (Spring Boot)        | 8082 |
| `tenderai-auth`      | Service d'authentification          | 8083 |
| `tenderai-ai`        | Service IA / LLM (FastAPI Python)   | 8000 |
| `tenderai-keycloak`  | SSO & gestion des rôles             | 8081 |
| `tenderai-db`        | Base de données PostgreSQL          | 5432 |
| `tenderai-discovery` | Eureka Service Discovery            | 8761 |

---

## RAG pour la matrice de conformité

### Pourquoi

Avant, le backend construisait un profil JSON de l'entreprise, regroupé par poste, et l'injectait en entier dans le prompt du LLM. Ce n'était pas du RAG, mais de l'injection de contexte. Trois limites en découlaient :

1. **Passage à l'échelle** : le profil doit tenir dans la fenêtre de contexte du LLM.
2. **Exigences combinées** : en regroupant par poste, on ne pouvait plus vérifier qu'*une même personne* cumule, par exemple, 5 ans d'expérience et une certification. Cela pouvait produire de faux CONFORME.
3. **Extraction redondante** : la matrice ré-extrayait « les 15 exigences principales » depuis un PDF tronqué, alors que les exigences sont déjà en base.

### Fonctionnement

```
Backend (Spring Boot)                    Service IA (FastAPI)
─────────────────────                    ────────────────────────────────────────────
exigences extraites (base)      ──────►  Pour chaque exigence :
documents de l'entreprise                  1. recherche par similarité (embeddings e5)
 (employé / projet / domaine)              2. recherche par mots-clés
                                           3. fusion des deux classements (RRF) → top 6
                                         Le LLM juge par lots de 10 exigences, uniquement
                                         sur les documents retrouvés, et cite ses preuves.
lignes + score                  ◄──────  Vérifications en Python, puis calcul du score.
```

- **Documents** : un par employé (poste, expérience, compétences, certifications valides), un par projet réalisé, un par domaine d'expertise. Ils sont reconstruits à chaque génération et ne contiennent aucun nom d'employé.
- **Embeddings** : `intfloat/multilingual-e5-base`, exécuté en local (aucun coût ni quota, et les données de l'entreprise ne sortent pas pour cette étape).
- **Recherche hybride** : la similarité sémantique comprend les reformulations ; la recherche par mots-clés retrouve les identifiants exacts (par exemple « ISO 27001 », qu'un embedding peut confondre avec « ISO 9001 »).
- **Fusion** : *Reciprocal Rank Fusion* : chaque document reçoit `1 / (60 + rang)` dans chaque classement, et les contributions s'additionnent. Les scores des deux méthodes n'étant pas comparables, seuls les rangs sont utilisés.

### Choix de conception

| Choix | Raison | Limite connue |
|---|---|---|
| Nouvel endpoint, ancien conservé, interrupteur de configuration | Comparer les deux versions, revenir en arrière sans redéployer | Deux chemins à maintenir |
| Exigences issues de la base (hors statut REJ) | Même liste et mêmes niveaux que dans l'application, plus de troncature à ce niveau | Les exigences « en attente » sont incluses : certaines peuvent être des faux positifs |
| Un document par employé, et non par poste | Une exigence combinée peut être vérifiée sur une même personne | La formulation des documents influence directement la qualité de la recherche |
| Index en mémoire avec cache par empreinte du contenu, plutôt que pgvector | Corpus petit ; évite de synchroniser l'index avec plusieurs entités et l'expiration des certificats | Index recalculé à chaque redémarrage |
| Lots de 10 exigences par appel LLM | Limite les erreurs de débit des modèles gratuits | Valeur de départ non optimisée |
| Pas de seuil de score | Les scores d'e5 sont resserrés (environ 0,7 à 0,9) : un seuil serait peu fiable | k = 6 fixe |

### Garde-fous

Le LLM ne décide pas seul. Le code Python :

- vérifie que chaque preuve citée correspond à un document réellement retrouvé ;
- rétrograde en NON_CONFORME une réponse CONFORME ou PARTIEL sans preuve valide ;
- reprend le niveau de criticité depuis l'extraction, et non depuis le LLM ;
- affiche dans la colonne « preuve » le texte des documents cités ;
- calcule le score global lui-même ;
- rejette une réponse incomplète ou invalide et passe au modèle suivant.

### Configuration

| Variable | Où | Rôle | Défaut |
|---|---|---|---|
| `TENDERAI_RAG_ENABLED` (propriété `tenderai.rag.enabled`) | Backend | Active le RAG ; sinon l'ancien chemin est utilisé | `false` |
| `TENDERAI_IA-SERVICE_URL` (propriété `tenderai.ia-service.url`) | Backend | Adresse du service IA | voir `docker-compose.yml` |
| `OPENROUTER_API_KEY` | Service IA (fichier `.env`) | Clé d'accès aux LLM | à renseigner |
| `EMBEDDING_MODEL` | Service IA | Modèle d'embedding | `intfloat/multilingual-e5-base` |
| `RAG_TOP_K` | Service IA | Nombre de documents retrouvés par exigence | `6` |
| `RAG_TAILLE_LOT` | Service IA | Exigences par appel au LLM | `10` |
| `RAG_DUMP_DIR` | Service IA | Si défini, écrit `dump_rag.json` (corpus, exigences et documents retrouvés) pour l'évaluation | désactivé |
| `EXTRACTION_SEUIL_UNIQUE` | Service IA | Au-delà de ce nombre de caractères, l'extraction se fait par blocs | `60000` |
| `EXTRACTION_TAILLE_BLOC` | Service IA | Taille maximale d'un bloc (plafonnée à 60 000) | `45000` |
| `EXTRACTION_CHEVAUCHEMENT` | Service IA | Une page n'est reprise dans le bloc suivant que si elle fait moins de ce nombre de caractères | `4000` |

### Limites connues

- La recherche par mots-clés est simple : tous les mots pèsent pareil (ce n'est pas du BM25) et la gestion du pluriel est naïve.
- `k`, la taille des lots et l'inclusion des exigences « en attente » sont des valeurs de départ, non optimisées.
- Extraction par blocs : le dédoublonnage des exigences vues deux fois dans le chevauchement est volontairement prudent (même type, pages voisines, mêmes nombres, libellés très proches). Des doublons peuvent subsister et sont à rejeter à la revue. Si un bloc échoue sur tous les modèles, l'extraction échoue (aucun résultat partiel silencieux).
- Un long document demande plusieurs appels au LLM : l'extraction est plus lente et plus exposée aux limites de débit des modèles gratuits.
- Le jugement du LLM varie d'un appel à l'autre, surtout sur les exigences combinées.
- La qualité du retrieval n'est pas encore mesurée sur des données réelles.

---

## Prérequis

Assurez-vous d'avoir installé sur votre machine :

- **Docker Desktop** → https://www.docker.com/products/docker-desktop/
- **Git** → https://git-scm.com/downloads
- *(uniquement pour lancer le service IA hors Docker)* **Python 3.12**

> Assurez-vous que Docker Desktop est **démarré** avant de continuer.

---

## Installation et lancement rapide

### 1. Cloner le projet

```bash
git clone <URL_DU_REPO>
cd TenderAI
```

### 2. Configurer les secrets

Copiez `.env.example` vers `.env`, puis renseignez **votre propre clé** `OPENROUTER_API_KEY`. Le fichier `.env` ne doit jamais être commité, et `.env.example` ne doit contenir que des valeurs factices.

### 3. Lancer l'application

Double-cliquez sur le fichier **`start-tenderai.bat`** à la racine du projet.

Ce script va automatiquement :
1. Créer le fichier `.env` à partir de `.env.example` s'il est absent.
2. Télécharger les images Docker nécessaires.
3. Démarrer les services de manière **séquentielle** pour optimiser le processeur (Base de données → Eureka → Gateway → Backend → Frontend).
4. Importer la configuration et les utilisateurs Keycloak.
5. Ouvrir l'application dans votre navigateur par défaut à la fin du processus.

*(Alternativement, pour une utilisation experte : `docker compose pull` puis `docker compose up -d`.)*

---

## Service IA en développement local (avec le RAG)

L'image Docker `tenderai-ai` n'a pas encore été reconstruite avec les dépendances du RAG. Pour utiliser le RAG, lancez le service IA sur votre machine.

**1. Créer l'environnement (Python 3.12 obligatoire)**

```bash
cd ai-service
py -3.12 -m venv .venv
.venv\Scripts\activate
python --version          # doit afficher Python 3.12.x
python -m pip install --upgrade pip
python -m pip install -r requirements.txt
```

Python 3.13 ne convient pas : `requirements.txt` impose `numpy<2` (via `langchain==0.3.7`), qui n'a pas de version précompilée pour Python 3.13 sous Windows.

**2. Configurer la clé** dans `ai-service/.env` : `OPENROUTER_API_KEY=...`

**3. Démarrer**

```bash
python -m uvicorn main:app --host 0.0.0.0 --port 8000
```

Le premier démarrage télécharge le modèle d'embedding (environ 1 Go) : attendez `Application startup complete`. L'option `--host 0.0.0.0` permet aux conteneurs d'atteindre le service ; sous Windows, n'autorisez le pare-feu que pour les réseaux privés.

**4. Pointer le backend vers ce service.** Dans `docker-compose.yml`, section `tenderai-backend` :

```yaml
TENDERAI_IA-SERVICE_URL: http://host.docker.internal:8000
TENDERAI_RAG_ENABLED: "true"
```

Ne démarrez pas le conteneur `tenderai-ai` en même temps : il occupe le même port 8000. Pour utiliser le conteneur à la place, remettez `http://tenderai-ai:8000`.

---

## Tests et évaluation

**Tests automatisés** (embedder et LLM simulés : ils valident la logique, pas la qualité du modèle réel) :

```bash
cd ai-service
python -m pip install pytest
python -m pytest test_rag.py -q
```

**Évaluation du retrieval sur des données réelles** :

1. Démarrez le service IA avec `RAG_DUMP_DIR=./rag_dump` (le dossier `rag_dump/` est dans `.gitignore`).
2. Générez une matrice depuis l'application : le fichier `rag_dump/dump_rag.json` contient le corpus réel, les exigences réelles et les documents retrouvés pour chacune.
3. Renseignez le champ `attendus` (identifiants des documents qui permettent de répondre) pour 20 à 30 exigences.
4. Lancez `python evaluer_rag.py rag_dump/dump_rag.json`.

L'outil calcule le **recall@k** (part des documents attendus retrouvés dans le top-k) et le **hit rate** (part des exigences dont au moins un bon document est retrouvé), et compare trois modes : hybride, similarité seule et mots-clés seuls. Un exemple fictif du format se trouve dans `ai-service/jeu_annote_exemple.json`.

**Résultats** : non encore mesurés sur des données réelles.

---

## Accès à l'application

Une fois les services démarrés :

* **Application TenderAI** : [http://localhost:8080](http://localhost:8080)
* **Console d'administration Keycloak** : [http://localhost:8081](http://localhost:8081) *(identifiants définis dans la configuration Keycloak)*

> 💡 **Initialisation de Keycloak** : aucune configuration manuelle n'est nécessaire. Keycloak charge automatiquement le fichier `keycloak/tenderai-realm.json` au premier démarrage. Le client `tenderai-backend` et les rôles sont déjà configurés.

---

## Arrêter l'application

```bash
# Arrêter tous les containers
docker compose down

# Arrêter ET supprimer les données (reset complet de la base de données)
docker compose down -v
```

> ⚠️ `-v` supprime les volumes : la base de données et la configuration Keycloak sont perdues.

---

## Commandes utiles

```bash
# Voir les logs en temps réel
docker compose logs -f

# Voir les logs d'un service spécifique
docker compose logs -f tenderai-backend
docker compose logs -f tenderai-ai

# Vérifier que tous les containers tournent
docker compose ps

# Vérifier quel chemin la matrice utilise (« mode RAG » ou « mode classique »)
docker logs tenderai-backend --tail 200 | findstr "mode"
```

---

## Sécurité et données

- Les secrets (`.env`, clés d'API) ne doivent jamais être commités. Une clé publiée par erreur doit être révoquée et remplacée.
- Les textes envoyés au LLM ne contiennent **aucun nom d'employé** : seulement le poste, l'expérience, les compétences et les certifications.
- Le fichier produit par `RAG_DUMP_DIR` contient des données de l'entreprise : à ne jamais commiter.
- Le service IA n'a pas d'authentification propre : ne l'exposez pas sur un réseau public.

---

## Feuille de route

1. Valider le RAG de bout en bout sur de vrais cahiers des charges, puis mesurer le retrieval et publier les résultats ici.
2. Valider l'extraction par blocs sur de vrais longs documents (nombre d'exigences, pages de fin bien représentées, doublons résiduels).
3. Reconstruire l'image Docker du service IA avec les dépendances du RAG.
4. Améliorer la recherche par mots-clés (BM25), puis ajuster `k` et la taille des lots d'après les mesures.
5. Demander au LLM de désigner les employés par « un employé » plutôt que par leur identifiant interne.