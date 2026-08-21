package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.EmployeCompetenceRequest;
import com.tenderai.tenderai_backend.dto.EmployeCompetenceResponse;
import com.tenderai.tenderai_backend.dto.EmployeResponse;
import com.tenderai.tenderai_backend.services.EmployeCompetenceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/employe_competence")
public class EmployeCompetenceController {
    private final EmployeCompetenceService service;

    public EmployeCompetenceController(EmployeCompetenceService service) {
        this.service = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<EmployeCompetenceResponse> creer(@RequestBody EmployeCompetenceRequest request) {
        EmployeCompetenceResponse response= service.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<EmployeCompetenceResponse> listerTous() {
        return service.listerTous();
    }
}
