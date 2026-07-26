package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.TypeExigenceResponse;
import com.tenderai.tenderai_backend.services.TypeExigenceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/type_exigence")
public class TypeExigenceController {
    private final TypeExigenceService typeExigenceService;

    public TypeExigenceController(TypeExigenceService typeExigenceService){
        this.typeExigenceService=typeExigenceService;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<TypeExigenceResponse> lister() {
        return typeExigenceService.listerTous();
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{code}")
    public TypeExigenceResponse rechercher(@PathVariable String code){
        return typeExigenceService.rechercherParCode(code);
    }
}
