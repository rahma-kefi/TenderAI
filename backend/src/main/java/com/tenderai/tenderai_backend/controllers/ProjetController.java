package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.ProjetRequest;
import com.tenderai.tenderai_backend.dto.ProjetResponse;
import com.tenderai.tenderai_backend.services.ProjetService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/projet")
public class ProjetController {
    private final ProjetService projetService;

    public ProjetController(ProjetService projetService) {
        this.projetService = projetService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<ProjetResponse> creer(@RequestBody ProjetRequest request) {
        ProjetResponse projet=projetService.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(projet);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<ProjetResponse> listerTous() {
        return projetService.listerTous();
    }
}
