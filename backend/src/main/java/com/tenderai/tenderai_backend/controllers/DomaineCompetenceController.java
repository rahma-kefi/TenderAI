package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.DomaineRequest;
import com.tenderai.tenderai_backend.dto.DomaineResponse;
import com.tenderai.tenderai_backend.services.DomaineService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/domaine_competence")
public class DomaineCompetenceController {
    private final DomaineService service;

    public DomaineCompetenceController(DomaineService service) {
        this.service = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<DomaineResponse> creer(@RequestBody DomaineRequest request) {
        DomaineResponse response= service.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<DomaineResponse> listerTous() {
        return service.listerTous();
    }
}
