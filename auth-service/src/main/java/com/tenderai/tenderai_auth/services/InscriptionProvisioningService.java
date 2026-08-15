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


    public void provisionner(CreationUtilisateurRequest requete) {
        String idKeycloak = keycloakAdminService.creerUtilisateur(
                requete.nom(), requete.prenom(), requete.email(), requete.username());

        try {
            keycloakAdminService.assignerRoleRealm(idKeycloak, requete.role());

            String motDePasse = generateurMotDePasse.generer();
            keycloakAdminService.definirMotDePasse(idKeycloak, motDePasse);

            emailService.envoyerIdentifiantsTemporaires(
                    requete.email(), requete.prenom(), requete.username(), motDePasse);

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
            //relance l'exception originale pour que le backend garde le statut ATT
            throw new KeycloakAdminException("Provisionnement echoue pour '" + requete.username() + "' : " + ex.getMessage(), ex);
        }
    }
}

