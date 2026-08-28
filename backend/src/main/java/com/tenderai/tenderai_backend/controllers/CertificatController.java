package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.CertificatRequest;
import com.tenderai.tenderai_backend.dto.CertificatResponse;
import com.tenderai.tenderai_backend.entities.Certificat;
import com.tenderai.tenderai_backend.services.CertificatService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> telecharger(@PathVariable Long id) {
        Certificat c = service.certificatRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Certificat introuvable"));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, c.getDocumentType())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + c.getNomDocument() + "\"")
                .body(c.getContenuDocument());
    }
}
