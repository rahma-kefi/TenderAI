package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.LotCreationRequest;
import com.tenderai.tenderai_backend.dto.LotResponse;
import com.tenderai.tenderai_backend.services.LotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/lots")
public class LotController {

    private final LotService lotService;

    public LotController(LotService lotService) {
        this.lotService = lotService;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/appel-offres/{idAppelOffres}")
    public List<LotResponse> lister(@PathVariable Long idAppelOffres) {
        return lotService.listerParAppelOffres(idAppelOffres);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/appel-offres/{idAppelOffres}")
    public ResponseEntity<LotResponse> creer(@PathVariable Long idAppelOffres,
                                              @Valid @RequestBody LotCreationRequest requete,
                                              Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lotService.creer(idAppelOffres, requete, auth));
    }
}
