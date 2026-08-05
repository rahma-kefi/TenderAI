package com.tenderai.tenderai_auth.services;

import com.tenderai.tenderai_auth.dto.CreationUtilisateurRequest;
import org.springframework.stereotype.Service;

@Service
public class InscriptionProvisioningService {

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
     * 3) generation + pose d'un mot de passe TEMPORAIRE (changement forcé
     *    au premier login) ;
     * 4) envoi de l'email a l'utilisateur avec ses identifiants.
     * Si une etape 1-3 echoue, une exception remonte et le Backend ne fera
     * PAS passer la demande a VAL (voir DemandeInscriptionService.approuver
     * cote backend) : pas de compte "fantome".
     */
    public void provisionner(CreationUtilisateurRequest requete) {
        String idKeycloak = keycloakAdminService.creerUtilisateur(
                requete.nom(), requete.prenom(), requete.email(), requete.username());

        keycloakAdminService.assignerRoleRealm(idKeycloak, requete.role());

        String motDePasseTemporaire = generateurMotDePasse.generer();
        keycloakAdminService.definirMotDePasseTemporaire(idKeycloak, motDePasseTemporaire);

        emailService.envoyerIdentifiantsTemporaires(
                requete.email(), requete.prenom(), requete.username(), motDePasseTemporaire);
    }
}
