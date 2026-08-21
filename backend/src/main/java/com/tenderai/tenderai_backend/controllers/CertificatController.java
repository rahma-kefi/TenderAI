package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.CertificatRequest;
import com.tenderai.tenderai_backend.dto.CertificatResponse;
import com.tenderai.tenderai_backend.services.CertificatService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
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
    public ResponseEntity<CertificatResponse> creer(@RequestBody CertificatRequest request) {
        CertificatResponse certificat= service.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(certificat);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<CertificatResponse> listerTous() {
        return service.listerTous();
    }
}
