package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.ExigenceCreationRequest;
import com.tenderai.tenderai_backend.dto.ExigenceResponse;
import com.tenderai.tenderai_backend.dto.ExigenceUpdateRequest;
import com.tenderai.tenderai_backend.services.ExigenceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/exigences")
public class ExigenceController {

    private final ExigenceService exigenceService;

    public ExigenceController(ExigenceService exigenceService) {
        this.exigenceService = exigenceService;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<ExigenceResponse> lister(@PathVariable Long idAppelOffres) {
        return exigenceService.listerParAppelOffres(idAppelOffres);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/{idAppelOffres}")
    public ResponseEntity<ExigenceResponse> creerManuellement(@PathVariable Long idAppelOffres,
                                                               @Valid @RequestBody ExigenceCreationRequest requete,
                                                               Authentication auth) {
        ExigenceResponse reponse = exigenceService.creerManuellement(idAppelOffres, requete, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PutMapping("/{idExigence}")
    public ExigenceResponse modifier(@PathVariable Long idAppelOffres,
                                      @PathVariable Long idExigence,
                                      @Valid @RequestBody ExigenceUpdateRequest requete) {
        return exigenceService.modifier(idExigence, requete);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/{idExigence}/valider")
    public ExigenceResponse valider(@PathVariable Long idAppelOffres,
                                     @PathVariable Long idExigence,
                                     Authentication auth) {
        return exigenceService.valider(idExigence, auth);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/{idExigence}/rejeter")
    public ExigenceResponse rejeter(@PathVariable Long idAppelOffres,
                                     @PathVariable Long idExigence,
                                     Authentication auth) {
        return exigenceService.rejeter(idExigence, auth);
    }
}
