package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.ProjetDetailResponse;
import com.tenderai.tenderai_backend.dto.ProjetReferenceRequest;
import com.tenderai.tenderai_backend.dto.ProjetReferenceResponse;
import com.tenderai.tenderai_backend.entities.Domaine;
import com.tenderai.tenderai_backend.entities.Employe;
import com.tenderai.tenderai_backend.entities.ProjetReference;
import com.tenderai.tenderai_backend.mappers.ProjetReferenceMapper;
import com.tenderai.tenderai_backend.repositories.DomaineCompetenceRepository;
import com.tenderai.tenderai_backend.repositories.EmployeRepository;
import com.tenderai.tenderai_backend.repositories.ProjetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjetReferenceService {
    private final ProjetRepository repository;
    private final ProjetReferenceMapper mapper;
    private final EmployeRepository employeRepository;
    private final DomaineCompetenceRepository domaineRepository;

    public ProjetReferenceService(ProjetRepository repository,
                                  ProjetReferenceMapper mapper,
                                  EmployeRepository employeRepository,
                                  DomaineCompetenceRepository domaineRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.employeRepository = employeRepository;
        this.domaineRepository = domaineRepository;
    }

    public ProjetReferenceResponse creer(ProjetReferenceRequest req) {
        ProjetReference e = mapper.toEntity(req);
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    public List<ProjetReferenceResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }

    //Renvoie les projets avec le nom de l'employé et le nom du domaine inclus
    @Transactional(readOnly = true)
    public List<ProjetDetailResponse> listerAvecDetails() {
        List<ProjetReference> projets = repository.findAll();

        Map<Long, Employe> employesParId = employeRepository.findAll().stream()
                .collect(Collectors.toMap(Employe::getIdEmploye, e -> e));

        Map<Long, Domaine> domainesParId = domaineRepository.findAll().stream()
                .collect(Collectors.toMap(Domaine::getIdDomaine, d -> d));

        return projets.stream().map(p -> {
            Employe emp = employesParId.get(p.getIdEmploye());
            Domaine dom = domainesParId.get(p.getIdDomaine());
            return new ProjetDetailResponse(
                    p.getIdprojet(),
                    p.getIdEmploye(),
                    emp != null ? emp.getNom() : "—",
                    emp != null ? emp.getPrenom() : "",
                    p.getTitre(),
                    p.getIdDomaine(),
                    dom != null ? dom.getNom() : "—",
                    p.getDescription()
            );
        }).toList();
    }
}

