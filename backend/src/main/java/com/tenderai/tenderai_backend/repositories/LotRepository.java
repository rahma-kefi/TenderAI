package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Lot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LotRepository extends JpaRepository<Lot, Long> {

    List<Lot> findByAppelOffresIdAppelOffres(Long idAppelOffres);
}