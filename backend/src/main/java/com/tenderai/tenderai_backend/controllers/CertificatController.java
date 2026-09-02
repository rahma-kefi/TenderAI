package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.CertificatDetailResponse;
import com.tenderai.tenderai_backend.dto.CertificatRequest;
import com.tenderai.tenderai_backend.dto.CertificatResponse;
import com.tenderai.tenderai_backend.entities.Certificat;
import com.tenderai.tenderai_backend.services.CertificatService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/certificat")
public class CertificatController {
    private final CertificatService service;

    public CertificatController(CertificatService service) {
        this.service = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<CertificatResponse> creer(@RequestPart("donnees") CertificatRequest request,
                                                    @RequestPart("fichier") MultipartFile fichier) {
        CertificatResponse certificat = service.creer(request, fichier);
        return ResponseEntity.status(HttpStatus.CREATED).body(certificat);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<CertificatResponse> listerTous() {
        return service.listerTous();
    }

    /**
     * Endpoint agrégé pour l'onglet Certificats du Profil Entreprise.
     * Renvoie chaque certificat avec le nom et prénom de l'employé inclus.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/details")
    public List<CertificatDetailResponse> listerAvecEmployes() {
        return service.listerAvecEmployes();
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> telecharger(@PathVariable Long id) {
        Certificat c = service.trouverParId(id);

        String mimeType = c.getDocumentType();
        org.springframework.http.MediaType mediaType;
        try {
            if (mimeType == null || mimeType.isBlank()) {
                mediaType = MediaType.APPLICATION_PDF;
            } else {
                mediaType = MediaType.parseMediaType(mimeType);
            }
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_PDF; // Fallback de sécurité
        }

        byte[] contenu = c.getContenuDocument();
        if (contenu == null) {
            contenu = new byte[0];
        }

        org.springframework.http.ContentDisposition contentDisposition = org.springframework.http.ContentDisposition.inline()
                .filename(c.getNomDocument() != null ? c.getNomDocument() : "document.pdf", java.nio.charset.StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .body(contenu);
    }
}
