package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.services.AppelOffresService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/appels-offres")
public class AppelOffresController {

    private final AppelOffresService appelOffresService;

    public AppelOffresController(AppelOffresService appelOffresService) {
        this.appelOffresService = appelOffresService;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping
    public List<AppelOffresResponse> lister() {
        return appelOffresService.lister();
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}")
    public AppelOffresResponse obtenir(@PathVariable Long id) {
        return appelOffresService.obtenir(id);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE,path="/")
    public ResponseEntity<AppelOffresResponse> creer(@RequestPart("donnees") AppelOffresCreationRequest requete,
                                                      @RequestPart("fichier") MultipartFile fichier) {
        AppelOffresResponse reponse = appelOffresService.creer(requete, fichier);
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> telechargerDocument(@PathVariable Long id) {
        byte[] contenu = appelOffresService.telechargerDocument(id);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment")
                .body(contenu);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PatchMapping("/{id}/statut")
    public AppelOffresResponse changerStatut(@PathVariable Long id, @RequestParam StatutTraitement nouveauStatut) {
        return appelOffresService.changerStatut(id, nouveauStatut);
    }
}
