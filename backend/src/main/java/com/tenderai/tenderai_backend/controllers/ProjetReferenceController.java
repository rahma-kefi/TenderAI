package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.ProjetDetailResponse;
import com.tenderai.tenderai_backend.dto.ProjetReferenceResponse;
import com.tenderai.tenderai_backend.dto.ProjetReferenceRequest;
import com.tenderai.tenderai_backend.services.ProjetReferenceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/projet")
public class ProjetReferenceController {
    private final ProjetReferenceService projetService;

    public ProjetReferenceController(ProjetReferenceService projetService) {
        this.projetService = projetService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<ProjetReferenceResponse> creer(@RequestBody ProjetReferenceRequest request) {
        ProjetReferenceResponse projet=projetService.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(projet);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<ProjetReferenceResponse> listerTous() {
        return projetService.listerTous();
    }

     // Renvoie chaque projet avec le nom de l'employé et le domaine inclus.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/details")
    public List<ProjetDetailResponse> listerAvecDetails() {
        return projetService.listerAvecDetails();
    }
}
