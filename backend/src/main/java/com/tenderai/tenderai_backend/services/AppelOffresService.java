package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

@Service
@Transactional
public class AppelOffresService {

    private final AppelOffresRepository appelOffresRepository;

    public AppelOffresService(AppelOffresRepository appelOffresRepository) {
        this.appelOffresRepository = appelOffresRepository;
    }

    public AppelOffresResponse creer(AppelOffresCreationRequest requete, MultipartFile fichier) {
        if (appelOffresRepository.findByReference(requete.reference()).isPresent()) {
            throw new IllegalArgumentException(
                    "Un appel d'offres avec la reference '" + requete.reference() + "' existe deja");
        }

        byte[] contenu;
        try {
            contenu = fichier.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier televerse impossible", e);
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

        return toResponse(appelOffresRepository.save(appelOffres));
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
        return getOuLeve(id).getContenuDocument();
    }

    public AppelOffresResponse changerStatut(Long id, StatutTraitement nouveauStatut) {
        AppelOffres appelOffres = getOuLeve(id);
        appelOffres.setStatut(nouveauStatut);
        return toResponse(appelOffresRepository.save(appelOffres));
    }

    private AppelOffres getOuLeve(Long id) {
        return appelOffresRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : " + id));
    }

    private AppelOffresResponse toResponse(AppelOffres a) {
        return new AppelOffresResponse(
                a.getIdAppelOffres(), a.getReference(), a.getTitre(), a.getOrganismeClient(),
                a.getDateLimiteReponse(), a.getDateTeleversement(), a.getBudgetEstime(),
                a.getStatut(), a.getNomFichierOriginal(), a.getContentType()
        );
    }
}
