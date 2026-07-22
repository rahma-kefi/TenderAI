package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Niveau;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NiveauRepository extends JpaRepository<Niveau,Long> {
    Optional<Niveau> findByValeur(Integer valeur);
}