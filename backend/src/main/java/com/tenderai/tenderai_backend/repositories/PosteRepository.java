package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Poste;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PosteRepository extends JpaRepository<Poste,Long > {
    Optional<Poste> findByIntitule(String intitule);
}
