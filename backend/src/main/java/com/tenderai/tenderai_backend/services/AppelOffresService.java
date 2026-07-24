package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Service de gestion du cycle de vie des Appels d'Offres.

 * Responsabilités :
 *  - Création et stockage du document PDF (en base, colonne bytea)
 *  - Consultation et téléchargement
 *  - Gestion des transitions de statut (TEL → ENC → ANA → VLD)
 */

@Service
@Transactional
public class AppelOffresService {

    private static final Logger log = LoggerFactory.getLogger(AppelOffresService.class);

    private final AppelOffresRepository appelOffresRepository;

    public AppelOffresService(AppelOffresRepository appelOffresRepository) {
        this.appelOffresRepository = appelOffresRepository;
    }

    /**
     * Crée un nouvel Appel d'Offres et stocke le document PDF en base de données.
     *
     * @param requete les métadonnées de l'AO
     * @param fichier le document PDF du cahier des charges
     * @return la réponse DTO de l'AO créé (statut = TEL)
     * @throws IllegalArgumentException si la référence est déjà utilisée
     */
    public AppelOffresResponse creer(AppelOffresCreationRequest requete, MultipartFile fichier) {
        if (appelOffresRepository.findByReference(requete.reference()).isPresent()) {
            throw new IllegalArgumentException(
                    "Un appel d'offres avec la référence '" + requete.reference() + "' existe déjà");
        }

        byte[] contenu;
        try {
            contenu = fichier.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier téléversé impossible", e);
        }

        AppelOffres appelOffres = AppelOffres.builder()
                .reference(requete.reference())
                .titre(requete.titre())
                .organismeClient(requete.organismeClient())
                .dateLimiteReponse(requete.dateLimiteReponse())
                .budgetEstime(requete.budgetEstime())
                .statut(StatutTraitement.TEL)
                .contenuDocument(contenu)
                .nomFichierOriginal(fichier.getOriginalFilename())
                .contentType(fichier.getContentType())
                .build();

        AppelOffres sauvegarde = appelOffresRepository.save(appelOffres);
        log.info("Appel d'offres créé : id={}, référence={}", sauvegarde.getIdAppelOffres(), sauvegarde.getReference());
        return toResponse(sauvegarde);
    }

    @Transactional(readOnly = true)
    public List<AppelOffresResponse> lister() {
        return appelOffresRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AppelOffresResponse obtenir(Long id) {
        return toResponse(getOuLeve(id));
    }

    @Transactional(readOnly = true)
    public byte[] telechargerDocument(Long id) {
        AppelOffres ao = getOuLeve(id);
        if (ao.getContenuDocument() == null) {
            throw new RessourceIntrouvableException("Aucun document associé à l'AO id=" + id);
        }
        return ao.getContenuDocument();
    }

    /**
     * Change le statut d'un Appel d'Offres.
     * Utilisé directement par l'API (changement manuel) et par ExtractionIaService.
     */
    public AppelOffresResponse changerStatut(Long id, StatutTraitement nouveauStatut) {
        AppelOffres ao = getOuLeve(id);
        StatutTraitement ancienStatut = ao.getStatut();
        ao.setStatut(nouveauStatut);
        AppelOffres sauvegarde = appelOffresRepository.save(ao);
        log.info("AO id={} : statut {} → {}", id, ancienStatut, nouveauStatut);
        return toResponse(sauvegarde);
    }

    // ─────────────────────────────────────────────
    // Méthodes privées
    // ─────────────────────────────────────────────
    //Cela me permet d'appeler getOuLeve(id) n'importe où dans mon service  sans faire de 'NullPointerException'."
    private AppelOffres getOuLeve(Long id) {
        return appelOffresRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : id=" + id));
    }

    private AppelOffresResponse toResponse(AppelOffres a) {
        return new AppelOffresResponse(
                a.getIdAppelOffres(),
                a.getReference(),
                a.getTitre(),
                a.getOrganismeClient(),
                a.getDateLimiteReponse(),
                a.getDateTeleversement(),
                a.getBudgetEstime(),
                a.getStatut(),
                a.getNomFichierOriginal(),
                a.getContentType()
        );
    }
}
