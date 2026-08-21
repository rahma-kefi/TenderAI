package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.CategorieCompetenceRequest;
import com.tenderai.tenderai_backend.dto.CategorieCompetenceResponse;
import com.tenderai.tenderai_backend.services.CategorieCompetenceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/categorie_competence")
public class CategorieCompetenceController {
    private final CategorieCompetenceService service;

    public CategorieCompetenceController(CategorieCompetenceService service) {
        this.service = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<CategorieCompetenceResponse> creer(@RequestBody CategorieCompetenceRequest request) {
        CategorieCompetenceResponse categorie=service.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(categorie);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<CategorieCompetenceResponse> listerTous() {
        return service.listerTous();
    }
}
