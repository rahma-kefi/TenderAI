package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.NiveauResponse;
import com.tenderai.tenderai_backend.services.NiveauService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/niveau")
public class NiveauController {
    private final NiveauService niveauService;

    public NiveauController(NiveauService niveauService){
        this.niveauService=niveauService;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<NiveauResponse> lister() {
        return niveauService.listerTous();
    }

}
