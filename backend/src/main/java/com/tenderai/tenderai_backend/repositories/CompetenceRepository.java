package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Competence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompetenceRepository extends JpaRepository<Competence, Long> {

    Optional<Competence> findByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCase(String nom);

    // Pre-filtrage deterministe avant envoi des candidats a /compare (FastAPI)
    List<Competence> findByNomContainingIgnoreCase(String motCle);
}