package com.tenderai.tenderai_auth.services;

import com.tenderai.tenderai_auth.dto.CreationUtilisateurRequest;
import com.tenderai.tenderai_auth.exceptions.KeycloakAdminException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class InscriptionProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(InscriptionProvisioningService.class);

    private final KeycloakAdminService keycloakAdminService;
    private final GenerateurMotDePasse generateurMotDePasse;
    private final EmailService emailService;

    public InscriptionProvisioningService(KeycloakAdminService keycloakAdminService,
                                          GenerateurMotDePasse generateurMotDePasse,
                                          EmailService emailService) {
        this.keycloakAdminService = keycloakAdminService;
        this.generateurMotDePasse = generateurMotDePasse;
        this.emailService = emailService;
    }

    /**
     * Orchestration complete appelee par InternalUserController :
     * 1) creation du compte Keycloak (active) ;
     * 2) assignation du role realm demande ;
     * 3) generation + pose d'un mot de passe TEMPORAIRE ;
     * 4) envoi de l'email a l'utilisateur avec ses identifiants.
     *
     * ROLLBACK COMPENSATOIRE : si l'etape 2 ou 3 echoue apres que le
     * compte a ete cree (etape 1), on supprime immediatement le compte
     * Keycloak. Cela evite un etat fantome ou le compte existe dans
     * Keycloak sans role ni mot de passe, et permet a l'admin de
     * retenter l'approbation sans obtenir un 409 "deja existant".
     */
    public void provisionner(CreationUtilisateurRequest requete) {
        String idKeycloak = keycloakAdminService.creerUtilisateur(
                requete.nom(), requete.prenom(), requete.email(), requete.username());

        try {
            keycloakAdminService.assignerRoleRealm(idKeycloak, requete.role());

            String motDePasseTemporaire = generateurMotDePasse.generer();
            keycloakAdminService.definirMotDePasseTemporaire(idKeycloak, motDePasseTemporaire);

            // Best-effort : l'email n'est pas critique pour l'atomicité
            emailService.envoyerIdentifiantsTemporaires(
                    requete.email(), requete.prenom(), requete.username(), motDePasseTemporaire);

        } catch (Exception ex) {
            // Rollback compensatoire : suppression du compte Keycloak pour
            // eviter un etat fantome (user sans role ni mot de passe).
            log.error("Echec apres creation du compte Keycloak pour '{}' — rollback en cours. Cause : {}",
                    requete.username(), ex.getMessage());
            try {
                keycloakAdminService.supprimerUtilisateur(idKeycloak);
                log.info("Rollback reussi : compte Keycloak '{}' supprime.", requete.username());
            } catch (Exception rollbackEx) {
                log.error("ECHEC DU ROLLBACK pour '{}' (id={}) : compte Keycloak orphelin a supprimer manuellement. Cause : {}",
                        requete.username(), idKeycloak, rollbackEx.getMessage());
            }
            // On relance l'exception originale pour que le backend garde le statut ATT
            throw new KeycloakAdminException("Provisionnement echoue pour '" + requete.username() + "' : " + ex.getMessage(), ex);
        }
    }
}

