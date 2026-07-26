<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Connexion - TenderAI</title>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <style>
        body, html {
            margin: 0;
            padding: 0;
            height: 100%;
            font-family: 'Inter', sans-serif;
            background-color: #f3f4f6; /* Gris très clair, style SaaS */
            display: flex;
            align-items: center;
            justify-content: center;
        }

        /* Conteneur principal centré */
        .login-container {
            width: 100%;
            max-width: 420px;
            padding: 2rem;
        }

        /* La carte blanche */
        .login-card {
            background: #ffffff;
            border-radius: 12px;
            box-shadow: 0 10px 25px -5px rgba(0, 0, 0, 0.1), 0 8px 10px -6px rgba(0, 0, 0, 0.1);
            padding: 2.5rem 2rem;
            border: 1px solid #e5e7eb;
        }

        /* En-tête de la carte */
        .login-header {
            text-align: center;
            margin-bottom: 2rem;
        }

        .login-logo {
            display: inline-flex;
            align-items: center;
            justify-content: center;
            width: 48px;
            height: 48px;
            background-color: #1e3a8a; 
            border-radius: 10px;
            margin-bottom: 1rem;
        }

        .login-logo svg {
            width: 24px;
            height: 24px;
            color: white;
        }

        .login-title {
            font-size: 1.5rem;
            font-weight: 700;
            color: #111827;
            margin: 0 0 0.5rem 0;
            letter-spacing: -0.025em;
        }

        .login-subtitle {
            font-size: 0.875rem;
            color: #6b7280;
            margin: 0;
        }

        /* Formulaire */
        .form-group {
            margin-bottom: 1.25rem;
        }

        .form-label {
            display: block;
            font-size: 0.875rem;
            font-weight: 500;
            color: #374151;
            margin-bottom: 0.5rem;
        }

        .form-input {
            width: 100%;
            padding: 0.625rem 0.75rem;
            border: 1px solid #d1d5db;
            border-radius: 6px;
            font-size: 0.875rem;
            color: #111827;
            box-sizing: border-box;
            transition: all 0.15s ease-in-out;
            outline: none;
            background-color: #f9fafb;
        }

        .form-input:focus {
            background-color: #ffffff;
            border-color: #3b82f6;
            box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.2);
        }

        /* Bouton de connexion */
        .btn-submit {
            width: 100%;
            padding: 0.625rem;
            background-color: #1e3a8a; /* Bleu corporate */
            color: white;
            border: none;
            border-radius: 6px;
            font-size: 0.875rem;
            font-weight: 600;
            cursor: pointer;
            transition: background-color 0.15s ease-in-out;
            margin-top: 0.5rem;
        }

        .btn-submit:hover {
            background-color: #1e40af;
        }

        /* Options supplémentaires (Mot de passe oublié) */
        .form-options {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-top: 1.5rem;
            font-size: 0.875rem;
        }

        .form-options a {
            color: #2563eb;
            text-decoration: none;
            font-weight: 500;
        }

        .form-options a:hover {
            text-decoration: underline;
        }

        /* Footer */
        .login-footer {
            text-align: center;
            margin-top: 2rem;
            font-size: 0.75rem;
            color: #9ca3af;
        }

        /* Alertes (erreurs) */
        .alert {
            background-color: #fef2f2;
            border-left: 4px solid #ef4444;
            padding: 1rem;
            margin-bottom: 1.5rem;
            color: #991b1b;
            font-size: 0.875rem;
            border-radius: 4px;
        }
    </style>
</head>
<body>

    <div class="login-container">
        <div class="login-card">
            
            <div class="login-header">
                <div class="login-logo">
                    <svg fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 002-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10" />
                    </svg>
                </div>
                <h1 class="login-title">Connexion à TenderAI</h1>
                <p class="login-subtitle">Veuillez entrer vos identifiants pour continuer.</p>
            </div>

            <#if message?has_content>
                <div class="alert">
                    ${kcSanitize(message.summary)?no_esc}
                </div>
            </#if>

<#-- Keycloak genere dynamiquement l'URL cryptee vers laquelle le formulaire doit envoyer les donnees -->
            <form action="${url.loginAction}" method="post">  
                
                <div class="form-group">
                    <label for="username" class="form-label">Identifiant</label>
                    <input id="username" name="username" type="text" class="form-input" placeholder="Identifiant" autofocus autocomplete="username" />
                </div>

                <div class="form-group">
                    <label for="password" class="form-label">Mot de passe</label>
                    <input id="password" name="password" type="password" class="form-input" placeholder="********" autocomplete="current-password" />
                </div>

                <button type="submit" class="btn-submit">Se connecter</button>

                <div class="form-options">
                    <label style="display: flex; align-items: center; gap: 0.5rem; color: #4b5563; cursor: pointer;">
                        <input type="checkbox" name="rememberMe" checked style="accent-color: #1e3a8a;">
                        Se souvenir de moi
                    </label>
                    <a href="#">Mot de passe oublié ?</a>
                </div>

            </form>

        </div>
        
        <div class="login-footer">
            &copy; 2026 SIMAC Tunisie. 
        </div>
    </div>

</body>
</html>
