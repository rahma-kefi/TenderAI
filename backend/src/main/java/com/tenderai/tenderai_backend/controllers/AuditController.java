package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.AuditResponse;
import com.tenderai.tenderai_backend.entities.Audit;
import com.tenderai.tenderai_backend.services.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/")
    public List<Audit> listerTout() {
        return auditService.listerTout();
    }
}
