package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.MatriceConformiteResponse;
import com.tenderai.tenderai_backend.services.MatriceConformiteService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appels-offres")
public class MatriceConformiteController {

    private final MatriceConformiteService matriceConformiteService;

    public MatriceConformiteController(MatriceConformiteService matriceConformiteService) {
        this.matriceConformiteService = matriceConformiteService;
    }

    /**
     * Génère la matrice de conformité IA et la retourne en JSON.
     * Accessible uniquement aux rôles COMMERCIAL et CHEF_PROJET.
     */
    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET')")
    @GetMapping("/{id}/matrice")
    public ResponseEntity<MatriceConformiteResponse> genererMatriceJson(@PathVariable Long id) {
        MatriceConformiteResponse response = matriceConformiteService.genererMatrice(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Convertit une matrice déjà générée (envoyée en JSON dans le body) en fichier Excel (.xlsx).
     * Ne rappelle PAS le service IA — utilise directement les données du frontend.
     * Accessible uniquement aux rôles COMMERCIAL et CHEF_PROJET.
     */
    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET')")
    @PostMapping("/{id}/matrice/excel")
    public ResponseEntity<byte[]> exporterMatriceExcel(
            @PathVariable Long id,
            @RequestBody MatriceConformiteResponse matrice) {

        byte[] excelBytes = matriceConformiteService.exporterMatriceExcel(matrice);

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"matrice-conformite-ao-" + id + ".xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
}
