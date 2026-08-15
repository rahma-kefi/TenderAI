package com.tenderai.tenderai_auth.controllers;

import com.tenderai.tenderai_auth.dto.CreationUtilisateurRequest;
import com.tenderai.tenderai_auth.dto.UserResponse;
import com.tenderai.tenderai_auth.dto.UsernameResponse;
import com.tenderai.tenderai_auth.services.InscriptionProvisioningService;
import com.tenderai.tenderai_auth.services.KeycloakAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/* Reservee aux appels service-a-service depuis le Backend, jamais exposee
 par le Gateway */
@RestController
@RequestMapping("/internal/utilisateurs")
public class InternalUserController {

    private final InscriptionProvisioningService provisioningService;
    private final KeycloakAdminService keycloakAdminService;
    private final com.tenderai.tenderai_auth.services.EmailService emailService;

    public InternalUserController(InscriptionProvisioningService provisioningService, KeycloakAdminService keycloakAdminService, com.tenderai.tenderai_auth.services.EmailService emailService) {
        this.provisioningService = provisioningService;
        this.keycloakAdminService = keycloakAdminService;
        this.emailService = emailService;
    }

    @PostMapping("/")
    public ResponseEntity<Void> creer(@Valid @RequestBody CreationUtilisateurRequest requete) {
        provisioningService.provisionner(requete);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/{id}/username")
    public UsernameResponse getUsername(@PathVariable String id) {
        return new UsernameResponse(keycloakAdminService.recupererUsernameParId(id));
    }

    @PostMapping("/rejet-email")
    public ResponseEntity<Void> envoyerEmailRejet(@Valid @RequestBody com.tenderai.tenderai_auth.dto.RejetEmailRequest requete) {
        emailService.envoyerNotificationRejet(requete.email(), requete.prenom(), requete.raison());
        return ResponseEntity.ok().build();
    }

    @GetMapping("par-role/{role}")
     public List<UserResponse> listerParRole(@PathVariable String role){
        return keycloakAdminService.listerUtilisateurParRole(role);
    }
}
