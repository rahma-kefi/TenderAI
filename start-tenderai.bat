@echo off
title TenderAI - Lancement de l'application
color 0A

echo.
echo  ========================================================
echo   TenderAI - Plateforme de gestion des appels d'offres
echo  ========================================================
echo.

REM Verification Docker
echo [1/5] Verification de Docker...
docker info > nul 2>&1
if %errorlevel% neq 0 goto docker_error
goto docker_ok

:docker_error
echo.
echo  ERREUR: Docker n'est pas demarre!
echo.
echo  Veuillez:
echo    1. Ouvrir "Docker Desktop" depuis le bureau ou le menu Demarrer
echo    2. Attendre que Docker soit pret (icone dans la barre systeme)
echo    3. Relancer ce fichier
echo.
pause
exit /b 1

:docker_ok
echo  Docker est pret.

REM Verification du fichier .env
echo.
echo [2/5] Verification de la configuration...
if exist ".env" goto env_found
if exist ".env.example" goto env_copy

:env_error
echo  ERREUR: Les fichiers .env et .env.example sont introuvables.
echo  Impossible de lancer l'application sans configuration.
pause
exit /b 1

:env_copy
echo  ATTENTION : Le fichier .env est manquant !
echo  Creation automatique a partir de .env.example...
copy .env.example .env > nul
goto env_done

:env_found
echo  Fichier .env trouve.

:env_done

REM Telechargement des images
echo.
echo [3/5] Telechargement des images Docker Hub...
echo  (premiere fois : peut prendre 5 a 15 minutes selon votre connexion)
echo.

REM docker compose pull

echo.
echo  Toutes les images sont telechargees.

REM Lancement des services sequentiel
echo.
echo [4/5] Lancement des services en sequence pour eviter la surcharge CPU...
echo.

echo  --^> Etape 1: Base de donnees et Keycloak
docker compose up -d tenderai-db tenderai-keycloak
timeout /t 15 /nobreak > nul
echo.

echo  --^> Etape 2: Discovery (Eureka)
docker compose up -d tenderai-discovery
timeout /t 15 /nobreak > nul
echo.

echo  --^> Etape 3: Gateway
docker compose up -d tenderai-gateway
timeout /t 10 /nobreak > nul
echo.

echo  --^> Etape 4: Backend, Auth et IA
docker compose up -d tenderai-backend tenderai-auth tenderai-ai
timeout /t 20 /nobreak > nul
echo.

echo  --^> Etape 5: Frontend
docker compose up -d tenderai-frontend
timeout /t 5 /nobreak > nul
echo.

if %errorlevel% neq 0 goto launch_error
goto launch_ok

:launch_error
echo.
echo  ERREUR lors du lancement. Consultez les logs.
pause
exit /b 1

:launch_ok

REM Attente finale et ouverture du navigateur
echo.
echo [5/5] Finalisation du demarrage...
echo  Veuillez patienter quelques secondes pour la synchronisation...
echo.
timeout /t 10 /nobreak > nul

echo.
echo  Ouverture de l'application dans le navigateur...
start http://localhost:8080

echo.
echo  ========================================================
echo   TenderAI est lance!
echo.
echo   Application  : http://localhost:8080
echo   Keycloak     : http://localhost:8081  (admin / admin)
echo.
echo   Pour arreter l'application : docker compose down
echo  ========================================================
echo.
pause
