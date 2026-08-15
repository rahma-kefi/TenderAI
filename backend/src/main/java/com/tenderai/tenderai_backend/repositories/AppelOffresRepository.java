package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.AppelOffres;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppelOffresRepository extends JpaRepository<AppelOffres, Long> {
    Optional<AppelOffres> findByReference(String reference);
    List<AppelOffres> findByCreeParOrTraitePar(String creePar, String traitePar);
    List<AppelOffres> findByCreePar(String sub);
}