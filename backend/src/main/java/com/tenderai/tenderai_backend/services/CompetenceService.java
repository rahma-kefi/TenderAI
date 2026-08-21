package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.CompetenceRequest;
import com.tenderai.tenderai_backend.dto.CompetenceResponse;
import com.tenderai.tenderai_backend.entities.CategorieCompetence;
import com.tenderai.tenderai_backend.entities.Competence;
import com.tenderai.tenderai_backend.mappers.CompetenceMapper;
import com.tenderai.tenderai_backend.repositories.CategorieCompetenceRepository;
import com.tenderai.tenderai_backend.repositories.CompetenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompetenceService {
    private final CompetenceRepository repository;
    private final CompetenceMapper mapper;
    private final CategorieCompetenceRepository categorieRepository;

    public CompetenceService(CompetenceRepository repository,
                             CompetenceMapper mapper,
                             CategorieCompetenceRepository categorieRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.categorieRepository = categorieRepository;
    }

    public CompetenceResponse creer(CompetenceRequest req) {
        // Vérification de doublon sur le nom (contrainte unique en base)
        if (repository.existsByNomIgnoreCase(req.nom())) {
            throw new IllegalArgumentException("Une compétence avec le nom « " + req.nom() + " » existe déjà.");
        }
        CategorieCompetence categorie = categorieRepository.findByCode(req.categorie())
                .orElseThrow(() -> new IllegalArgumentException("Categorie introuvable : " + req.categorie()));
        Competence e = mapper.toEntity(req);
        e.setIdCategorie(categorie.getIdCategorie());
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    @Transactional(readOnly = true)
    public List<CompetenceResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
