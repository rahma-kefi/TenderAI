package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.ProjetEntrepriseRequest;
import com.tenderai.tenderai_backend.dto.ProjetEntrepriseResponse;
import com.tenderai.tenderai_backend.dto.ProjetEntrepriseResponse.EmployeSimpleDto;
import com.tenderai.tenderai_backend.entities.Employe;
import com.tenderai.tenderai_backend.entities.ProjetEntreprise;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.repositories.EmployeRepository;
import com.tenderai.tenderai_backend.repositories.ProjetEntrepriseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjetEntrepriseService {

    private final ProjetEntrepriseRepository repository;
    private final EmployeRepository employeRepository;

    public ProjetEntrepriseService(ProjetEntrepriseRepository repository,
                                   EmployeRepository employeRepository) {
        this.repository = repository;
        this.employeRepository = employeRepository;
    }


    @Transactional
    public ProjetEntrepriseResponse creer(ProjetEntrepriseRequest req) {
        // Charger les membres de l'équipe
        Set<Employe> equipe = new HashSet<>();
        if (req.idEmployes() != null && !req.idEmployes().isEmpty()) {
            for (Long idEmp : req.idEmployes()) {
                Employe emp = employeRepository.findById(idEmp)
                        .orElseThrow(() -> new RessourceIntrouvableException(
                                "Employé introuvable : id=" + idEmp));
                equipe.add(emp);
            }
        }

        ProjetEntreprise pe = ProjetEntreprise.builder()
                .titre(req.titre())
                .description(req.description())
                .idDomaine(req.idDomaine())
                .dateCreation(LocalDateTime.now())
                .employes(equipe)
                .build();

        pe = repository.save(pe);
        return toResponse(pe);
    }


    @Transactional(readOnly = true)
    public List<ProjetEntrepriseResponse> listerTous() {
        return repository.findAllWithEmployesAndDomaine().stream()
                .map(this::toResponse)
                .toList();
    }


    private ProjetEntrepriseResponse toResponse(ProjetEntreprise pe) {
        String nomDomaine = pe.getDomaine() != null ? pe.getDomaine().getNom() : null;

        List<EmployeSimpleDto> equipe = pe.getEmployes() == null
                ? List.of()
                : pe.getEmployes().stream()
                        .map(e -> new EmployeSimpleDto(e.getIdEmploye(), e.getNom(), e.getPrenom()))
                        .collect(Collectors.toList());

        return new ProjetEntrepriseResponse(
                pe.getIdProjetEntreprise(),
                pe.getTitre(),
                pe.getDescription(),
                pe.getIdDomaine(),
                nomDomaine,
                equipe
        );
    }
}
