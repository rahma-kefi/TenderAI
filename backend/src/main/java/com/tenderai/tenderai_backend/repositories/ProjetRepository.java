package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Projet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjetRepository extends JpaRepository<Projet,Long> {

    Optional<Projet> countByIdDomaine(Long idDomaine);
}
