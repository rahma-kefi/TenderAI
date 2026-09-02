package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.CompetenceDetailResponse;
import com.tenderai.tenderai_backend.dto.CompetenceRequest;
import com.tenderai.tenderai_backend.dto.CompetenceResponse;
import com.tenderai.tenderai_backend.services.CompetenceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/competence")
public class CompetenceController {
    private final CompetenceService service;

    public CompetenceController(CompetenceService service) {
        this.service = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<?> creer(@RequestBody CompetenceRequest request) {
        try {
            CompetenceResponse competence = service.creer(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(competence);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<CompetenceResponse> listerTous() {
        return service.listerTous();
    }


     // Renvoie chaque compétence avec les employés associés inclus.

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/details")
    public List<CompetenceDetailResponse> listerAvecEmployes() {
        return service.listerAvecEmployes();
    }
}

