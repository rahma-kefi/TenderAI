package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.JalonCreationRequest;
import com.tenderai.tenderai_backend.dto.JalonResponse;
import com.tenderai.tenderai_backend.dto.JalonUpdateRequest;
import com.tenderai.tenderai_backend.services.JalonService;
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
@RequestMapping("/api/appels-offres/{idAppelOffres}/jalons")
public class JalonController {

    private final JalonService jalonService;

    public JalonController(JalonService jalonService) {
        this.jalonService = jalonService;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping
    public List<JalonResponse> lister(@PathVariable Long idAppelOffres) {
        return jalonService.listerParAppelOffres(idAppelOffres);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping
    public ResponseEntity<JalonResponse> creerManuellement(@PathVariable Long idAppelOffres,
                                                            @Valid @RequestBody JalonCreationRequest requete,
                                                            Authentication auth) {
        JalonResponse reponse = jalonService.creerManuellement(idAppelOffres, requete, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PutMapping("/{idJalon}")
    public JalonResponse modifier(@PathVariable Long idAppelOffres,
                                   @PathVariable Long idJalon,
                                   @Valid @RequestBody JalonUpdateRequest requete) {
        return jalonService.modifier(idJalon, requete);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/{idJalon}/valider")
    public JalonResponse valider(@PathVariable Long idAppelOffres,
                                  @PathVariable Long idJalon,
                                  Authentication auth) {
        return jalonService.valider(idJalon, auth);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/{idJalon}/rejeter")
    public JalonResponse rejeter(@PathVariable Long idAppelOffres,
                                  @PathVariable Long idJalon,
                                  Authentication auth) {
        return jalonService.rejeter(idJalon, auth);
    }
}
