package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.DemandeInscriptionResponse;
import com.tenderai.tenderai_backend.dto.RejeterDemandeRequest;
import com.tenderai.tenderai_backend.entities.DemandeInscription;
import com.tenderai.tenderai_backend.services.DemandeInscriptionService;
import io.github.resilience4j.spring6.retry.configure.RetryAspect;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.tenderai.tenderai_backend.dto.DemandeInscriptionRequest;

import java.util.List;


@RestController
@RequestMapping("/api/demande-inscription")
public class DemandeInscriptionController {

    private final DemandeInscriptionService demandeInscriptionService;

    public DemandeInscriptionController(DemandeInscriptionService demandeInscriptionService, RetryAspect retryAspect){
        this.demandeInscriptionService= demandeInscriptionService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/")
    public List<DemandeInscriptionResponse> lister(){
        return demandeInscriptionService.listerTout();
    }

    @PostMapping("/")
    public ResponseEntity<DemandeInscriptionResponse> soumettre(@Valid @RequestBody DemandeInscriptionRequest requete) {
        return ResponseEntity.ok(demandeInscriptionService.soumettre(requete));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/approuver")
    public ResponseEntity<DemandeInscriptionResponse> approuver(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(demandeInscriptionService.approuver(id, auth));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/rejeter")
    public ResponseEntity<DemandeInscriptionResponse> rejeter(@PathVariable Long id,
                                                              @Valid @RequestBody RejeterDemandeRequest requete,
                                                              Authentication auth) {
        return ResponseEntity.ok(demandeInscriptionService.rejeter(id, requete.raisonRejet(), auth));
    }
}
