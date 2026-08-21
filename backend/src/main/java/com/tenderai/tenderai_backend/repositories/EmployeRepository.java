package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Employe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeRepository extends JpaRepository<Employe, Long> {

    List<Employe> findByIdPoste(Long idPoste);

    // Exigences du type "au moins X ans d'experience, poste Y"
    List<Employe> findByIdPosteAndAnneesExperienceGreaterThanEqual(Long idPoste, Integer anneesMin);
}