package com.tenderai.tenderai_backend.controllers;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.services.AppelOffresService;
import com.tenderai.tenderai_backend.services.ExportService;
import com.tenderai.tenderai_backend.services.ExtractionIaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;

/**
 * Contrôleur REST pour la gestion des Appels d'Offres.
 *
 * Endpoints :
 *  GET    /api/appels-offres           → liste tous les AO
 *  GET    /api/appels-offres/{id}      → détail d'un AO
 *  POST   /api/appels-offres/          → créer un AO (multipart : données + fichier PDF)
 *  GET    /api/appels-offres/{id}/document → télécharger le PDF
 *  PATCH  /api/appels-offres/{id}/statut   → changer le statut manuellement
 *  POST   /api/appels-offres/{id}/extraire → lancer l'extraction IA
 *  GET    /api/appels-offres/{id}/export   → télécharger la matrice CSV
 */
@RestController
@RequestMapping("/api/appels-offres")
public class AppelOffresController {

    private final AppelOffresService appelOffresService;
    private final ExtractionIaService extractionIaService;
    private final ExportService exportService;

    public AppelOffresController(AppelOffresService appelOffresService,
                                 ExtractionIaService extractionIaService,
                                 ExportService exportService) {
        this.appelOffresService = appelOffresService;
        this.extractionIaService = extractionIaService;
        this.exportService = exportService;
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/")
    public List<AppelOffresResponse> lister(Authentication auth) {
        return appelOffresService.lister(auth);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}")
    public AppelOffresResponse obtenir(@PathVariable Long id,Authentication auth) {
        return appelOffresService.obtenir(auth,id);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, path = "/")
    public ResponseEntity<AppelOffresResponse> creer(
            @RequestPart("donnees") AppelOffresCreationRequest requete,
            @RequestPart("fichier") MultipartFile fichier,
            Authentication auth) {
        AppelOffresResponse reponse = appelOffresService.creer(requete, fichier, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }

    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> telechargerDocument(@PathVariable Long id,Authentication auth) {
        byte[] contenu = appelOffresService.telechargerDocument(auth,id);
        AppelOffresResponse ao = appelOffresService.obtenir(auth,id);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + ao.nomFichierOriginal() + "\"")
                .contentType(MediaType.parseMediaType(ao.contentType() != null ? ao.contentType() : "application/pdf"))
                .body(contenu);
    }

    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PatchMapping("/{id}/statut")
    public AppelOffresResponse changerStatut(@PathVariable Long id,
                                             @RequestParam StatutTraitement nouveauStatut,
                                             Authentication auth) {
        return appelOffresService.changerStatut(id, nouveauStatut, auth);
    }

    /**
     * Déclenche l'extraction IA pour l'AO donné.
     * Le statut passe de TEL → ENC puis ANA une fois terminé.
     *
     * @return un Map JSON : { "exigencesCreees": N, "jalonsCreees": M }
     */
    @PreAuthorize("hasAnyRole('CHEF_PROJET')")
    @PostMapping("/{id}/extraire")
    public ResponseEntity<Map<String, Integer>> extraire(@PathVariable Long id) {
        Map<String, Integer> resultat = extractionIaService.extraireEtPersister(id);
        return ResponseEntity.ok(resultat);
    }

    /**
     * Exporte la matrice de conformité d'un AO au format CSV.
     * Compatible Excel (séparateur point-virgule, encodage UTF-8 avec BOM).
     */
    @PreAuthorize("hasAnyRole('COMMERCIAL','CHEF_PROJET','ADMIN')")
    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> exporter(@PathVariable Long id) {
        byte[] csv = exportService.exporterCsv(id);
        return ResponseEntity.ok()
                .header("Content-Disposition",
                        "attachment; filename=\"matrice-conformite-ao-" + id + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
