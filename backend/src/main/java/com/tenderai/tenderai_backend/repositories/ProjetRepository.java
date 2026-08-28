package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.ProjetReference;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjetRepository extends JpaRepository<ProjetReference, Long> {

    long countByIdDomaine(Long idDomaine);
}
