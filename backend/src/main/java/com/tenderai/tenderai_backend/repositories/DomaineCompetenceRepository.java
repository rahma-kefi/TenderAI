package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.DomaineCompetence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DomaineCompetenceRepository extends JpaRepository<DomaineCompetence, Long> {

    Optional<DomaineCompetence> findByNomIgnoreCase(String nom);
}