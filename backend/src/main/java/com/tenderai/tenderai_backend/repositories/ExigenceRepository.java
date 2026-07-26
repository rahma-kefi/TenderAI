package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Exigence;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExigenceRepository extends JpaRepository<Exigence, Long> {
    //afficher tout les exigence d'un appel d'offre donné
    List<Exigence> findByIdAppelOffres(Long idAppelOffres);

    List<Exigence> findByStatutValidation(StatutValidation statutValidation);
    List<Exigence> findByIdTypeExigence(Long idTypeExigence);
}