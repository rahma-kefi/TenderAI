package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.*;
import com.tenderai.tenderai_backend.entities.CategorieCompetence;
import com.tenderai.tenderai_backend.entities.Competence;
import com.tenderai.tenderai_backend.entities.EmployeCompetence;
import com.tenderai.tenderai_backend.mappers.CompetenceMapper;
import com.tenderai.tenderai_backend.repositories.CategorieCompetenceRepository;
import com.tenderai.tenderai_backend.repositories.CompetenceRepository;
import com.tenderai.tenderai_backend.repositories.EmployeCompetenceRepository;
import com.tenderai.tenderai_backend.repositories.EmployeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CompetenceService {
    private final CompetenceRepository repository;
    private final CompetenceMapper mapper;
    private final CategorieCompetenceRepository categorieRepository;
    private final EmployeCompetenceRepository employeCompetenceRepository;
    private final EmployeRepository employeRepository;

    public CompetenceService(CompetenceRepository repository,
                             CompetenceMapper mapper,
                             CategorieCompetenceRepository categorieRepository,
                             EmployeCompetenceRepository employeCompetenceRepository,
                             EmployeRepository employeRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.categorieRepository = categorieRepository;
        this.employeCompetenceRepository = employeCompetenceRepository;
        this.employeRepository = employeRepository;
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
        return repository.findAllWithCategorie().stream()
                .map(mapper::toResponse)
                .toList();
    }

    //Renvoie chaque compétence avec la liste des employés qui la maîtrisent
    @Transactional(readOnly = true)
    public List<CompetenceDetailResponse> listerAvecEmployes() {
        // Requête 1 : toutes les compétences + catégorie
        List<Competence> competences = repository.findAllWithCategorie();

        // Requête 2 : toutes les liaisons avec l'employé (JOIN FETCH côté repository)
        List<EmployeCompetence> toutesLiaisons = employeCompetenceRepository.findAllWithEmploye();

        // Index : idCompetence -> liste des liaisons
        Map<Long, List<EmployeCompetence>> liaisonsParCompetence = toutesLiaisons.stream()
                .collect(Collectors.groupingBy(EmployeCompetence::getIdCompetence));

        // Assemblage des DTOs
        return competences.stream().map(c -> {
            CategorieCompetenceResponse cat = c.getCategorie() != null
                    ? new CategorieCompetenceResponse(
                            c.getCategorie().getIdCategorie(),
                            c.getCategorie().getCode(),
                            c.getCategorie().getLibelle())
                    : null;

            List<EmployeMaitriseDto> employes = liaisonsParCompetence
                    .getOrDefault(c.getIdCompetence(), List.of())
                    .stream()
                    .map(lien -> new EmployeMaitriseDto(
                            lien.getEmploye().getIdEmploye(),
                            lien.getEmploye().getNom(),
                            lien.getEmploye().getPrenom(),
                            lien.getNiveauMaitrise()))
                    .toList();

            return new CompetenceDetailResponse(c.getIdCompetence(), c.getNom(), cat, employes);
        }).toList();
    }
}

