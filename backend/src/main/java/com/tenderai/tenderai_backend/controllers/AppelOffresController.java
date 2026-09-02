package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.dto.UtilisateurResponse;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.services.AppelOffresService;
import com.tenderai.tenderai_backend.services.ExtractionIaService;
import org.springframework.core.ParameterizedTypeReference;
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
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/appels-offres")
public class AppelOffresController {

    private final AppelOffresService appelOffresService;
    private final ExtractionIaService extractionIaService;
    private final RestClient authServiceRestClient;

    public AppelOffresController(AppelOffresService appelOffresService,
                                 ExtractionIaService extractionIaService, RestClient authServiceRestClient) {
        this.appelOffresService = appelOffresService;
        this.extractionIaService = extractionIaService;
        this.authServiceRestClient = authServiceRestClient;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<AppelOffresResponse> lister(Authentication auth) {
        return appelOffresService.lister(auth);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}")
    public AppelOffresResponse obtenir(@PathVariable Long id,Authentication auth) {
        return appelOffresService.obtenir(auth,id);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, path = "/")
    public ResponseEntity<AppelOffresResponse> creer(
            @RequestPart("donnees") AppelOffresCreationRequest requete,
            @RequestPart("fichier") MultipartFile fichier,
            Authentication auth) {
        AppelOffresResponse reponse = appelOffresService.creer(requete, fichier, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/valider")
    public AppelOffresResponse valider(@PathVariable("id") Long id, Authentication auth){
        return appelOffresService.valider(auth, id);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET','ADMIN','COMMERCIAL')")
    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> telechargerDocument(@PathVariable Long id,Authentication auth) {
        byte[] contenu = appelOffresService.telechargerDocument(auth,id);
        AppelOffresResponse ao = appelOffresService.obtenir(auth,id);
        
        org.springframework.http.ContentDisposition contentDisposition = org.springframework.http.ContentDisposition.attachment()
                .filename(ao.nomFichierOriginal() != null ? ao.nomFichierOriginal() : "document.pdf", java.nio.charset.StandardCharsets.UTF_8)
                .build();
                
        return ResponseEntity.ok()
                .header("Content-Disposition", contentDisposition.toString())
                .contentType(org.springframework.http.MediaType.parseMediaType(ao.contentType() != null ? ao.contentType() : "application/pdf"))
                .body(contenu);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PatchMapping("/{id}/statut")
    public AppelOffresResponse changerStatut(@PathVariable Long id,
                                             @RequestParam StatutTraitement nouveauStatut,
                                             Authentication auth) {
        return appelOffresService.changerStatut(id, nouveauStatut, auth);
    }


    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/{id}/extraire")
    public ResponseEntity<Map<String, Integer>> extraire(@PathVariable Long id) {
        Map<String, Integer> resultat = extractionIaService.extraireEtPersister(id);
        return ResponseEntity.ok(resultat);
    }

    @PreAuthorize("hasRole('COMMERCIAL')")
    @GetMapping("/chef-projet-disponibles")
    public List<UtilisateurResponse> listerChefProjetDisponible(){
        return authServiceRestClient.get()
                .uri("/internal/utilisateurs/par-role/CHEF_PROJET")
                .retrieve()
                .body(new ParameterizedTypeReference<List<UtilisateurResponse>>() {});
    }

}
