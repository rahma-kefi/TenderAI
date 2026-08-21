package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.CategorieCompetence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategorieCompetenceRepository extends JpaRepository<CategorieCompetence, Long> {

    Optional<CategorieCompetence> findByCode(String code);
}