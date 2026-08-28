package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.ProjetEntrepriseRequest;
import com.tenderai.tenderai_backend.dto.ProjetEntrepriseResponse;
import com.tenderai.tenderai_backend.services.ProjetEntrepriseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projet-entreprise")
public class ProjetEntrepriseController {

    private final ProjetEntrepriseService service;

    public ProjetEntrepriseController(ProjetEntrepriseService service) {
        this.service = service;
    }


    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<ProjetEntrepriseResponse> creer(@RequestBody ProjetEntrepriseRequest request) {
        ProjetEntrepriseResponse response = service.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','CHEF_PROJET')")
    @GetMapping("/")
    public List<ProjetEntrepriseResponse> listerTous() {
        return service.listerTous();
    }
}
