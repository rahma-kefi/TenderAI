package com.tenderai.tenderai_auth.services;

import com.tenderai.tenderai_auth.config.KeycloakProperties;
import com.tenderai.tenderai_auth.exceptions.KeycloakAdminException;
import com.tenderai.tenderai_auth.exceptions.UtilisateurDejaExistantException;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

/**
 * Seul point du systeme qui appelle l'API Admin de Keycloak (/admin/realms/...).
 * S'authentifie avec le client de service "tenderai-auth-admin" (client_credentials,
 * role realm-management:manage-users) : totalement distinct du client public
 * "tenderai-backend" utilise pour le login des utilisateurs finaux.
 */
@Service
public class KeycloakAdminService {

    private final RestClient keycloakRestClient;
    private final KeycloakProperties properties;

    public KeycloakAdminService(RestClient keycloakRestClient, KeycloakProperties properties) {
        this.keycloakRestClient = keycloakRestClient;
        this.properties = properties;
    }

    /**
     * Cree l'utilisateur (compte active) et retourne son id Keycloak (sub).
     * Leve UtilisateurDejaExistantException si l'email ou le username est deja pris
     * (Keycloak renvoie 409 dans ce cas).
     */
    public String creerUtilisateur(String nom, String prenom, String email, String username) {
        String jetonAdmin = obtenirJetonAdmin();

        Map<String, Object> corps = Map.of(
                "username", username,
                "email", email,
                "firstName", prenom,
                "lastName", nom,
                "enabled", true,
                "emailVerified", true
        );

        try {
            var reponse = keycloakRestClient.post()
                    .uri(properties.adminUsersUri())
                    .header("Authorization", "Bearer " + jetonAdmin)
                    .body(corps)
                    .retrieve()
                    .toBodilessEntity();

            String location = reponse.getHeaders().getFirst("Location");
            if (location == null) {
                throw new KeycloakAdminException("Keycloak n'a pas renvoyé l'identifiant du nouvel utilisateur");
            }
            // Location: .../admin/realms/tenderai/users/{id}
            return location.substring(location.lastIndexOf('/') + 1);

        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 409) {
                throw new UtilisateurDejaExistantException(
                        "Un utilisateur avec cet email ou ce nom d'utilisateur existe déjà dans Keycloak");
            }
            throw new KeycloakAdminException("Échec de la création de l'utilisateur dans Keycloak", ex);
        }
    }

    /**
     * Fixe un mot de passe TEMPORAIRE : temporary=true force Keycloak à exiger
     * un changement de mot de passe (requiredAction UPDATE_PASSWORD) dès la
     * première connexion. C'est ce qui rend sûr l'envoi du mot de passe par email.
     */
    public void definirMotDePasseTemporaire(String idUtilisateurKeycloak, String motDePasse) {
        String jetonAdmin = obtenirJetonAdmin();

        Map<String, Object> corps = Map.of(
                "type", "password",
                "value", motDePasse,
                "temporary", false
        );

        try {
            keycloakRestClient.put()
                    .uri(properties.adminUsersUri() + "/{id}/reset-password", idUtilisateurKeycloak)
                    .header("Authorization", "Bearer " + jetonAdmin)
                    .body(corps)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw new KeycloakAdminException("Échec de la définition du mot de passe temporaire", ex);
        }
    }

    /** Assigne le role realm (CHEF_PROJET / COMMERCIAL) demande dans la demande d'inscription. */
    public void assignerRoleRealm(String idUtilisateurKeycloak, String nomRole) {
        String jetonAdmin = obtenirJetonAdmin();

        Map<String, Object> role = recupererRoleRealm(nomRole, jetonAdmin);

        try {
            keycloakRestClient.post()
                    .uri(properties.adminUsersUri() + "/{id}/role-mappings/realm", idUtilisateurKeycloak)
                    .header("Authorization", "Bearer " + jetonAdmin)
                    .body(List.of(role))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw new KeycloakAdminException("Échec de l'assignation du rôle " + nomRole, ex);
        }
    }

    /**
     * Supprime un utilisateur Keycloak par son id.
     * Utilise uniquement dans le rollback compensatoire de InscriptionProvisioningService
     * quand une etape post-creation echoue (role introuvable, mot de passe...).
     */
    public void supprimerUtilisateur(String idUtilisateurKeycloak) {
        String jetonAdmin = obtenirJetonAdmin();
        try {
            keycloakRestClient.delete()
                    .uri(properties.adminUsersUri() + "/{id}", idUtilisateurKeycloak)
                    .header("Authorization", "Bearer " + jetonAdmin)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw new KeycloakAdminException(
                    "Echec de la suppression de l'utilisateur Keycloak " + idUtilisateurKeycloak, ex);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> recupererRoleRealm(String nomRole, String jetonAdmin) {
        try {
            return keycloakRestClient.get()
                    .uri(properties.adminRealmRoleUri(nomRole))
                    .header("Authorization", "Bearer " + jetonAdmin)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientResponseException ex) {
            throw new KeycloakAdminException("Rôle realm introuvable dans Keycloak : " + nomRole + " (HTTP " + ex.getStatusCode() + " - " + ex.getResponseBodyAsString() + ")", ex);
        }
    }

    private String obtenirJetonAdmin() {
        MultiValueMap<String, String> corps = new LinkedMultiValueMap<>();
        corps.add("grant_type", "client_credentials");
        corps.add("client_id", properties.adminClientId());
        corps.add("client_secret", properties.adminClientSecret());

        try {
            var reponse = keycloakRestClient.post()
                    .uri(properties.tokenUri())
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .body(corps)
                    .retrieve()
                    .body(Map.class);
            return (String) reponse.get("access_token");
        } catch (RestClientResponseException ex) {
            throw new KeycloakAdminException("Échec de l'authentification du compte de service admin", ex);
        }
    }

    /**
     * Recupere le username Keycloak correspondant a un id (sub). Utilise pour
     * l'affichage cote backend (ex: "traite par") sans jamais stocker le username
     * directement en base, qui garde uniquement le sub, stable et unique.
     */
    @SuppressWarnings("unchecked")
    public String recupererUsernameParId(String idUtilisateurKeycloak) {
        String jetonAdmin = obtenirJetonAdmin();

        try {
            Map<String, Object> utilisateur = keycloakRestClient.get()
                    .uri(properties.adminUsersUri() + "/{id}", idUtilisateurKeycloak)
                    .header("Authorization", "Bearer " + jetonAdmin)
                    .retrieve()
                    .body(Map.class);

            return utilisateur != null ? (String) utilisateur.get("username") : null;

        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new KeycloakAdminException("Utilisateur introuvable dans Keycloak : " + idUtilisateurKeycloak);
            }
            throw new KeycloakAdminException("Échec de la récupération du username", ex);
        }
    }
}
