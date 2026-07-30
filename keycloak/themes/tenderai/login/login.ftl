<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Connexion - TenderAI</title>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800;900&display=swap" rel="stylesheet">
    <link href="${url.resourcesPath}/css/login.css" rel="stylesheet" />
</head>
<body>

    <div class="tenderai-wrapper">
        
        <!-- Panneau Gauche (Branding) -->
        <div class="tenderai-left">
            <div class="brand-content">
                
                <div class="brand-logo">
                    <div class="brand-logo-icon">T</div>
                    <div class="brand-name">Tender<span>AI</span></div>
                </div>

                <div class="brand-tagline">
                    <h1>Gérez vos Appels d'Offres avec l'Intelligence Artificielle</h1>
                    <p>La plateforme nouvelle génération pour extraire, analyser et structurer vos cahiers des charges en quelques secondes.</p>
                </div>

                <div class="brand-features">
                    <div class="feature-item">
                        <div class="feature-icon">
                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10b981" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                        <div class="feature-text">Extraction automatisée des critères</div>
                    </div>
                    <div class="feature-item">
                        <div class="feature-icon">
                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10b981" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                        <div class="feature-text">Génération de matrices de conformité</div>
                    </div>
                    <div class="feature-item">
                        <div class="feature-icon">
                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10b981" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                        <div class="feature-text">Gain de temps massif sur les réponses</div>
                    </div>
                </div>

                <div class="brand-footer">
                    &copy; 2026 SIMAC Tunisie.
                </div>
                
            </div>
        </div>

        <!-- Panneau Droit (Formulaire) -->
        <div class="tenderai-right">
            <div class="form-container">
                
                <div class="form-header">
                    <h2>Bienvenue</h2>
                    <p>Veuillez entrer vos identifiants pour accéder à votre espace.</p>
                </div>

                <#if message?has_content>
                    <div class="alert <#if message.type = 'error'>alert-error<#elseif message.type = 'success'>alert-success<#elseif message.type = 'warning'>alert-warning<#else>alert-error</#if>">
                        <span class="alert-icon">
                            <#if message.type = 'error'>⚠️</#if>
                            <#if message.type = 'success'>✅</#if>
                            <#if message.type = 'warning'>⚠️</#if>
                        </span>
                        <span>${kcSanitize(message.summary)?no_esc}</span>
                    </div>
                </#if>

                <form action="${url.loginAction}" method="post">
                    
                    <div class="form-group">
                        <label for="username">Identifiant</label>
                        <div class="input-wrapper">

                            <input id="username" name="username" type="text" placeholder="Entrez votre identifiant" autofocus autocomplete="username" />
                        </div>
                    </div>

                    <div class="form-group">
                        <label for="password">Mot de passe</label>
                        <div class="input-wrapper">

                            <input id="password" name="password" type="password" placeholder="••••••••" autocomplete="current-password" />
                        </div>
                    </div>



                    <button type="submit" class="btn-login">
                        Se connecter
                    </button>



                </form>
                
            </div>
        </div>
        
    </div>

</body>
</html>
