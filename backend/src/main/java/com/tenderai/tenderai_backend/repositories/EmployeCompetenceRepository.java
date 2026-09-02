package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.EmployeCompetence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EmployeCompetenceRepository
        extends JpaRepository<EmployeCompetence, Long> {

    List<EmployeCompetence> findByIdEmploye(Long idEmploye);

    // Requete cle pour la matrice : qui maitrise cette competence, et a quel niveau
    List<EmployeCompetence> findByIdCompetence(Long idCompetence);

    List<EmployeCompetence> findByIdCompetenceAndNiveauMaitriseGreaterThanEqual(Long idCompetence, Short niveauMin);

    /**
     * Charge toutes les liaisons employe_competence avec l'employé en JOIN FETCH
     * pour éviter le problème N+1 lors de la construction du DTO agrégé.
     */
    @Query("SELECT ec FROM EmployeCompetence ec JOIN FETCH ec.employe")
    List<EmployeCompetence> findAllWithEmploye();
}