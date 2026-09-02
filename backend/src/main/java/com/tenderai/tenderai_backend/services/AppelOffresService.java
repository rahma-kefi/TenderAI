package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.dto.UtilisateurResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.exception.AccesInterditException;
import com.tenderai.tenderai_backend.exception.TransitionInvalideException;
import com.tenderai.tenderai_backend.mappers.AppelOffresMapper;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import com.tenderai.tenderai_backend.services.common.KeycloakUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.Authentication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class AppelOffresService {

    private static final Logger log = LoggerFactory.getLogger(AppelOffresService.class);

    private final AppelOffresRepository appelOffresRepository;
    private final AppelOffresMapper appelOffresMapper;
    private final KeycloakUtils keycloakUtils;
    private final RestClient authServiceRestClient;
    private final AuditService auditService;

    public AppelOffresService(AppelOffresRepository appelOffresRepository,
                              AppelOffresMapper appelOffresMapper,
                              KeycloakUtils keycloakUtils,
                              @Qualifier("authServiceRestClient") RestClient authServiceRestClient, AuditService auditService) {
        this.appelOffresRepository = appelOffresRepository;
        this.appelOffresMapper = appelOffresMapper;
        this.keycloakUtils = keycloakUtils;
        this.authServiceRestClient = authServiceRestClient;
        this.auditService = auditService;
    }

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


        String traitePar;
        if(keycloakUtils.hasRole(auth,"COMMERCIAL")){
            if(requete.chefProjetSub()==null || requete.chefProjetSub().isBlank()){
                throw new IllegalArgumentException("Un commercial doit désigner un chef de projet");
            }
            traitePar=validerEtRecupererChefProjet(requete.chefProjetSub());
        }else{
            traitePar= keycloakUtils.idKeycloak(auth);
        }

        AppelOffres appelOffres = appelOffresMapper.toEntity(requete);
        appelOffres.setStatut(StatutTraitement.TEL);
        appelOffres.setContenuDocument(contenu);
        appelOffres.setNomFichierOriginal(fichier.getOriginalFilename());
        appelOffres.setContentType(fichier.getContentType());
        appelOffres.setCreePar(keycloakUtils.idKeycloak(auth));
        appelOffres.setTraitePar(traitePar);

        AppelOffres sauvegarde = appelOffresRepository.save(appelOffres);
        log.info("Appel d'offres créé : id={}, référence={} , créePar={} , traitePar={}", sauvegarde.getIdAppelOffres(), sauvegarde.getReference(),
                sauvegarde.getCreePar(), sauvegarde.getTraitePar());
        auditService.enregistrer(sauvegarde.getTitre(), sauvegarde.getIdAppelOffres(), "TELEVERSEMENT",null,null,null);
        return appelOffresMapper.toResponse(sauvegarde);
    }

    //Seul l'admin peut voir toute la liste des AO avec le username du créateur
    @Transactional(readOnly = true)
    public List<AppelOffresResponse> lister(Authentication auth) {
        if (keycloakUtils.hasRole(auth, "ADMIN")) {
            return appelOffresRepository.findAllByOrderByDateTeleversementDesc().stream()
                    .map(ao -> {
                        AppelOffresResponse base = appelOffresMapper.toResponse(ao);
                        // Résolution UUID → username via auth-service
                        String usernameCree = resolverUsername(ao.getCreePar());
                        String usernameTraite = resolverUsername(ao.getTraitePar());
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
                                usernameCree != null ? usernameCree : ao.getCreePar(),
                                usernameTraite != null ? usernameTraite : ao.getTraitePar()
                        );
                    })
                    .toList();
        }
        if(keycloakUtils.hasRole(auth,"COMMERCIAL")){
            return appelOffresRepository.findByCreeParOrderByDateTeleversementDesc(keycloakUtils.idKeycloak(auth))
                    .stream().map(appelOffresMapper::toResponse).toList();
        }
        // CHEF_PROJET : résoudre creePar et traitePar en usernames pour distinguer les AOs créés par un commercial
        String currentSub = keycloakUtils.idKeycloak(auth);
        return appelOffresRepository.findByCreeParOrTraiteParOrderByDateTeleversementDesc(currentSub, currentSub)
                .stream().map(ao -> {
                    AppelOffresResponse base = appelOffresMapper.toResponse(ao);
                    String usernameCree = resolverUsername(ao.getCreePar());
                    String usernameTraite = resolverUsername(ao.getTraitePar());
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
                            usernameCree != null ? usernameCree : ao.getCreePar(),
                            usernameTraite != null ? usernameTraite : ao.getTraitePar()
                    );
                }).toList();
    }

    @Transactional(readOnly = true)
    public AppelOffresResponse obtenir(Authentication auth,Long id) {
        AppelOffres ao= getOuLeve(id);
        verifierProprietaire(ao,auth);
        AppelOffresResponse base = appelOffresMapper.toResponse(ao);
        if (keycloakUtils.hasRole(auth, "ADMIN")) {
            String usernameCree   = resolverUsername(ao.getCreePar());
            String usernameTraite = resolverUsername(ao.getTraitePar());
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
                    usernameCree   != null ? usernameCree   : ao.getCreePar(),
                    usernameTraite != null ? usernameTraite : ao.getTraitePar()
            );
        }
        return base;
    }

    public AppelOffresResponse valider(Authentication auth, Long idAppelOffres){
        AppelOffres ao=getOuLeve(idAppelOffres);
        exigerStatut(ao,StatutTraitement.ANA,"VALIDER");
        StatutTraitement ancien=ao.getStatut();
        ao.setStatut(StatutTraitement.VLD);
        AppelOffres sauvegarde=appelOffresRepository.save(ao);
        auditService.enregistrer(ao.getTitre(),idAppelOffres,"VALIDER","STATUT",ancien.name(),sauvegarde.getStatut().name());
        return appelOffresMapper.toResponse(sauvegarde);
    }

    public void exigerStatut(AppelOffres ao, StatutTraitement statutAttendu,String action){
        if(ao.getStatut() != statutAttendu){
            throw new TransitionInvalideException("Impossible de"+action+" un appel d'offre " +
                    "dont le statut est"+ao.getStatut());
        }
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
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AppelOffresResponse changerStatut(Long id, StatutTraitement nouveauStatut, Authentication auth) {
        AppelOffres ao = getOuLeve(id);
        verifierProprietaire(ao, auth);
        StatutTraitement ancienStatut = ao.getStatut();
        ao.setStatut(nouveauStatut);
        AppelOffres sauvegarde = appelOffresRepository.save(ao);
        log.info("AO id={} : statut {} → {}", id, ancienStatut, nouveauStatut);
        return appelOffresMapper.toResponse(sauvegarde);
    }

    public void verifierProprietaire(AppelOffres ao, Authentication auth) {
        if (auth != null) {
            if (keycloakUtils.hasRole(auth, "ADMIN")) {
                return; // l'ADMIN passe toujours
            }
            String currentUserId = keycloakUtils.idKeycloak(auth);
            if (!ao.getTraitePar().equals(currentUserId) && !ao.getCreePar().equals(currentUserId)) {
                throw new AccesInterditException("Vous n'êtes pas autorisé à manipuler cet appel d'offres.");
            }
        }
    }


    // Permet d'appeler getOuLeve(id) n'importe où dans mon service sans faire de 'NullPointerException'.
    //accessible depuis les autres services du même package, pas depuis l'extérieur
    AppelOffres getOuLeve(Long id) {
        return appelOffresRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : id=" + id));
    }

     // Résout un UUID Keycloak (sub) en username lisible via auth-service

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

    private String validerEtRecupererChefProjet(String chefProjetSub) {
        List<UtilisateurResponse> chefsValides = authServiceRestClient.get()
                .uri("/internal/utilisateurs/par-role/CHEF_PROJET")
                .retrieve()
                .body(new ParameterizedTypeReference<List<UtilisateurResponse>>() {});

        boolean valide = chefsValides != null && chefsValides.stream()
                .anyMatch(c -> c.idKeycloak().equals(chefProjetSub));

        if (!valide) {
            throw new IllegalArgumentException(
                    "L'utilisateur désigné n'a pas le rôle CHEF_PROJET ou n'existe pas : " + chefProjetSub);
        }
        return chefProjetSub;
    }


}
