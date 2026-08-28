package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Domaine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DomaineCompetenceRepository extends JpaRepository<Domaine, Long> {

    Optional<Domaine> findByNomIgnoreCase(String nom);
}