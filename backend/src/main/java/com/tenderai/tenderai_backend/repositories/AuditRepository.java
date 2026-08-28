package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Audit;
import com.tenderai.tenderai_backend.entities.TypeExigence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditRepository extends JpaRepository<Audit,Long> {
    //historique complet d'une ligne precise
    List<Audit> findByNomEntiteAndIdEntiteOrderByDateActionDesc(String nomEntite, Long idEntite);

    // Tous les audits triés du plus récent au plus ancien
    List<Audit> findAllByOrderByDateActionDesc();
}
