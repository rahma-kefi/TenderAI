package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.EmployeRequest;
import com.tenderai.tenderai_backend.dto.EmployeResponse;
import com.tenderai.tenderai_backend.entities.Employe;
import com.tenderai.tenderai_backend.services.EmployeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/employe")
public class EmployeController {

    private final EmployeService employeService;

    public EmployeController(EmployeService employeService) {
        this.employeService = employeService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<EmployeResponse> creerEmploye(@RequestBody EmployeRequest request){
        EmployeResponse employe=employeService.creerEmployer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(employe);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/")
    public List<EmployeResponse> listerTout(){
        return employeService.listerTout();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{idPoste}")
    public List<EmployeResponse> listerParPoste(@PathVariable Long idPoste){
        return employeService.listerParPoste(idPoste);
    }
}
