package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.MatriceConformiteResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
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
     * Récupère la matrice de conformité (JSON structuré) enregistrée en base pour un appel d'offres.
     * Utilisé pour l'affichage à l'écran dans l'onglet "Matrice" de l'appli.
     * Accessible uniquement aux rôles COMMERCIAL et CHEF_PROJET.
     */
    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET')")
    @GetMapping("/{id}/matrice")
    public ResponseEntity<MatriceConformiteResponse> getMatriceJson(@PathVariable Long id) {
        MatriceConformiteResponse response = matriceConformiteService.getMatrice(id);
        if (response == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(response);
    }

    /**
     * Génère la matrice de conformité via le service IA, puis sauvegarde DIRECTEMENT
     * et automatiquement le JSON (pour l'affichage) ET le fichier Excel (pour le
     * téléchargement) en base, dans la même transaction. Retourne le JSON au frontend.
     * Accessible uniquement aux rôles COMMERCIAL et CHEF_PROJET.
     */
    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET')")
    @PostMapping("/{id}/matrice")
    public ResponseEntity<MatriceConformiteResponse> genererMatriceJson(@PathVariable Long id) {
        MatriceConformiteResponse response = matriceConformiteService.genererMatrice(id);
        return ResponseEntity.ok(response);
    }


    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET')")
    @GetMapping("/{id}/matrice/excel")
    public ResponseEntity<byte[]> telechargerMatriceExcel(@PathVariable("id") Long idAppelOffres) {
        byte[] excelBytes = matriceConformiteService.getMatriceExcel(idAppelOffres);
        if (excelBytes == null) {
            return ResponseEntity.noContent().build();
        }

        String nomFichier = matriceConformiteService.genererNomFichierExcel(idAppelOffres);   // ← ici

        String nomFichierEncode = java.net.URLEncoder.encode(nomFichier, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + nomFichier + "\"; filename*=UTF-8''" + nomFichierEncode)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
}