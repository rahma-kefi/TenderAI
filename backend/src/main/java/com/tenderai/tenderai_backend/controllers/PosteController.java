package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.PosteRequest;
import com.tenderai.tenderai_backend.dto.PosteResponse;
import com.tenderai.tenderai_backend.services.PosteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/poste")
public class PosteController {
    private final PosteService posteService;

    public PosteController(PosteService posteService) {
        this.posteService = posteService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/")
    public ResponseEntity<PosteResponse> creer(@RequestBody PosteRequest request) {
        PosteResponse poste=posteService.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(poste);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<PosteResponse> listerTous() {
        return posteService.listerTous();
    }
}
