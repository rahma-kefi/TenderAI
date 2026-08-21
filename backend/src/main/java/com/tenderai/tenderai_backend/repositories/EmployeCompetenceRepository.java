package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.EmployeCompetence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeCompetenceRepository
        extends JpaRepository<EmployeCompetence, Long> {

    List<EmployeCompetence> findByIdEmploye(Long idEmploye);

    // Requete cle pour la matrice : qui maitrise cette competence, et a quel niveau
    List<EmployeCompetence> findByIdCompetence(Long idCompetence);

    List<EmployeCompetence> findByIdCompetenceAndNiveauMaitriseGreaterThanEqual(Long idCompetence, Short niveauMin);
}