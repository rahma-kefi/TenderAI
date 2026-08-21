package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.DomaineCompetenceRequest;
import com.tenderai.tenderai_backend.dto.DomaineCompetenceResponse;
import com.tenderai.tenderai_backend.services.DomaineCompetenceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/domaine_competence")
public class DomaineCompetenceController {
    private final DomaineCompetenceService service;

    public DomaineCompetenceController(DomaineCompetenceService service) {
        this.service = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<DomaineCompetenceResponse> creer(@RequestBody DomaineCompetenceRequest request) {
        DomaineCompetenceResponse response= service.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<DomaineCompetenceResponse> listerTous() {
        return service.listerTous();
    }
}
