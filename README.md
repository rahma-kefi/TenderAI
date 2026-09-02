# TenderAI 

Plateforme intelligente d’analyse de documents
de marchés publics par intelligence artificielle
---

## 🏗️ Architecture

```

  Navigateur  →  API Gateway (port 8080)             
          ┌────────────┴────────────┐                
    Auth Service              Backend Spring Boot     
    (port 8083)               (port 8082)            
          │                        │                 
       Keycloak              PostgreSQL + AI Service  
      (port 8081)                (port 8000)         
                                                     
                  Frontend Angular                   
               (Servi via l'API Gateway)             

```

| Service              | Description                        | Port |
|----------------------|------------------------------------|------|
| `tenderai-frontend`  | Interface Angular (via Nginx)       | N/A (via 8080) |
| `tenderai-gateway`   | Point d'entrée API & Frontend      | 8080 |
| `tenderai-backend`   | Logique métier (Spring Boot)        | 8082 |
| `tenderai-auth`      | Service d'authentification          | 8083 |
| `tenderai-ai`        | Service IA / LLM (FastAPI Python)   | 8000 |
| `tenderai-keycloak`  | SSO & gestion des rôles             | 8081 |
| `tenderai-db`        | Base de données PostgreSQL          | 5432 |
| `tenderai-discovery` | Eureka Service Discovery            | 8761 |

---

## ✅ Prérequis

Assurez-vous d'avoir installé sur votre machine :

- **Docker Desktop** → https://www.docker.com/products/docker-desktop/
- **Git** → https://git-scm.com/downloads

> ⚠️ Assurez-vous que Docker Desktop est **démarré** avant de continuer.

---

## Installation et lancement rapide

L'application a été conçue pour démarrer en un seul clic, avec toutes les configurations pré-établies pour le jury/l'encadrant.

### 1. Cloner le projet

```bash
git clone <URL_DU_REPO>
cd TenderAI
```

### 2. Lancer l'application

Double-cliquez simplement sur le fichier **`start-tenderai.bat`** à la racine du projet.

Ce script intelligent va automatiquement :
1. Détecter l'absence de fichier `.env` et le créer à partir de `.env.example` (avec des mots de passe sécurisés par défaut et la clé IA pré-configurée).
2. Télécharger toutes les images Docker nécessaires.
3. Démarrer les services de manière **séquentielle** pour optimiser le processeur (Base de données → Eureka → Gateway → Backend → Frontend).
4. Importer la configuration et les utilisateurs Keycloak.
5. Ouvrir l'application dans votre navigateur par défaut à la fin du processus.

*(Alternativement, pour une utilisation experte, vous pouvez utiliser `docker compose pull` puis `docker compose up -d`)*

---

## 🌐 Accès à l'application

Une fois les services démarrés :

* **Application TenderAI** : [http://localhost:8080](http://localhost:8080)
* **Console d'administration Keycloak** : [http://localhost:8081](http://localhost:8081) *(admin / admin)*

> 💡 **Initialisation de Keycloak** : Vous n'avez aucune configuration manuelle à faire ! La base de données Keycloak charge automatiquement le fichier `keycloak/tenderai-realm.json` au premier démarrage. Le client `tenderai-backend` et les rôles sont déjà configurés.

---

## 🛑 Arrêter l'application

```bash
# Arrêter tous les containers
docker compose down

# Arrêter ET supprimer les données (reset complet de la base de données)
docker compose down -v
```

---

## 🔧 Commandes utiles

```bash
# Voir les logs en temps réel
docker compose logs -f

# Voir les logs d'un service spécifique
docker compose logs -f tenderai-backend
docker compose logs -f tenderai-ai

# Vérifier que tous les containers tournent
docker compose ps
```
