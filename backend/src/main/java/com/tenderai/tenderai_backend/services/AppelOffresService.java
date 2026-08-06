package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.exception.AccesInterditException;
import com.tenderai.tenderai_backend.mappers.AppelOffresMapper;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import com.tenderai.tenderai_backend.services.common.KeycloakUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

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
    private final AppelOffresMapper appelOffresMapper;
    private final KeycloakUtils keycloakUtils;
    private final RestClient authServiceRestClient;

    public AppelOffresService(AppelOffresRepository appelOffresRepository,
                              AppelOffresMapper appelOffresMapper,
                              KeycloakUtils keycloakUtils,
                              @Qualifier("authServiceRestClient") RestClient authServiceRestClient) {
        this.appelOffresRepository = appelOffresRepository;
        this.appelOffresMapper = appelOffresMapper;
        this.keycloakUtils = keycloakUtils;
        this.authServiceRestClient = authServiceRestClient;
    }

    /**
     * Crée un nouvel Appel d'Offres et stocke le document PDF en base de données.
     *
     * @param requete les métadonnées de l'AO
     * @param fichier le document PDF du cahier des charges
     * @return la réponse DTO de l'AO créé (statut = TEL)
     * @throws IllegalArgumentException si la référence est déjà utilisée
     */
    public AppelOffresResponse creer(AppelOffresCreationRequest requete, MultipartFile fichier, Authentication auth) {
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

        AppelOffres appelOffres = appelOffresMapper.toEntity(requete);
        appelOffres.setStatut(StatutTraitement.TEL);
        appelOffres.setContenuDocument(contenu);
        appelOffres.setNomFichierOriginal(fichier.getOriginalFilename());
        appelOffres.setContentType(fichier.getContentType());
        appelOffres.setTraitePar(keycloakUtils.idKeycloak(auth));

        AppelOffres sauvegarde = appelOffresRepository.save(appelOffres);
        log.info("Appel d'offres créé : id={}, référence={}", sauvegarde.getIdAppelOffres(), sauvegarde.getReference());
        return appelOffresMapper.toRespone(sauvegarde);
    }

    //Seul l'admin peut voir toute la liste des AO avec le username du créateur
    @Transactional(readOnly = true)
    public List<AppelOffresResponse> lister(Authentication auth) {
        if (keycloakUtils.hasRole(auth, "ADMIN")) {
            return appelOffresRepository.findAll().stream()
                    .map(ao -> {
                        AppelOffresResponse base = appelOffresMapper.toRespone(ao);
                        // Résolution UUID → username via auth-service
                        String username = resolverUsername(ao.getTraitePar());
                        return new AppelOffresResponse(
                                base.idAppelOffres(),
                                base.reference(),
                                base.titre(),
                                base.organismeClient(),
                                base.dateLimiteReponse(),
                                base.dateTeleversement(),
                                base.budgetEstime(),
                                base.statut(),
                                base.nomFichierOriginal(),
                                base.contentType(),
                                username != null ? username : ao.getTraitePar()
                        );
                    })
                    .toList();
        } else {
            return appelOffresRepository.findByTraitePar(keycloakUtils.idKeycloak(auth))
                    .stream().map(appelOffresMapper::toRespone).toList();
        }
    }

    @Transactional(readOnly = true)
    public AppelOffresResponse obtenir(Authentication auth,Long id) {
        AppelOffres ao= getOuLeve(id);
        verifierProprietaire(ao,auth);
        return appelOffresMapper.toRespone(ao);
    }

    @Transactional(readOnly = true)
    public byte[] telechargerDocument(Authentication auth,Long id) {
        AppelOffres ao = getOuLeve(id);
        verifierProprietaire(ao,auth);
        if (ao.getContenuDocument() == null) {
            throw new RessourceIntrouvableException("Aucun document associé à l'AO id=" + id);
        }
        return ao.getContenuDocument();
    }

    /**
     * Récupère le contenu du document PDF sans vérification de propriétaire.
     * Réservé aux appels internes (ex: ExtractionIaService).
     */
    @Transactional(readOnly = true)
    public byte[] telechargerDocumentInterne(Long id) {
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
    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public AppelOffresResponse changerStatut(Long id, StatutTraitement nouveauStatut, Authentication auth) {
        AppelOffres ao = getOuLeve(id);
        verifierProprietaire(ao, auth);
        StatutTraitement ancienStatut = ao.getStatut();
        ao.setStatut(nouveauStatut);
        AppelOffres sauvegarde = appelOffresRepository.save(ao);
        log.info("AO id={} : statut {} → {}", id, ancienStatut, nouveauStatut);
        return appelOffresMapper.toRespone(sauvegarde);
    }

    public void verifierProprietaire(AppelOffres ao, Authentication auth) {
        if (auth != null) {
            if (keycloakUtils.hasRole(auth, "ADMIN")) {
                return; // l'ADMIN passe toujours
            }
            String currentUserId = keycloakUtils.idKeycloak(auth);
            if (!ao.getTraitePar().equals(currentUserId)) {
                throw new AccesInterditException("Vous n'êtes pas autorisé à manipuler cet appel d'offres.");
            }
        }
    }

    // ─────────────────────────────────────────────
    // Méthodes privées
    // ─────────────────────────────────────────────
    // Permet d'appeler getOuLeve(id) n'importe où dans mon service sans faire de 'NullPointerException'.
    private AppelOffres getOuLeve(Long id) {
        return appelOffresRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : id=" + id));
    }

    /**
     * Résout un UUID Keycloak (sub) en username lisible via auth-service.
     * Retourne null si l'utilisateur est introuvable ou si auth-service est indisponible,
     * le appelant utilise alors l'UUID brut comme fallback.
     */
    private String resolverUsername(String uuid) {
        if (uuid == null || uuid.isBlank()) return null;
        try {
            var reponse = authServiceRestClient.get()
                    .uri("/internal/utilisateurs/{id}/username", uuid)
                    .retrieve()
                    .body(Map.class);
            return reponse != null ? (String) reponse.get("username") : null;
        } catch (Exception ex) {
            log.warn("Impossible de résoudre le username pour UUID={} : {}", uuid, ex.getMessage());
            return null;
        }
    }


}
