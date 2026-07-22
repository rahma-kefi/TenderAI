package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Jalon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JalonRepository extends JpaRepository<Jalon, Long> {

    List<Jalon> findByAppelOffresIdAppelOffres(Long idAppelOffres);
}