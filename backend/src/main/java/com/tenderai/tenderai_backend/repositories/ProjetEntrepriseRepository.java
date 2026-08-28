package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.ProjetEntreprise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjetEntrepriseRepository extends JpaRepository<ProjetEntreprise, Long> {

    /** Compte les projets réalisés dans un domaine donné (pour les stats du profil IA). */
    long countByIdDomaine(Long idDomaine);

    /** Récupère tous les projets avec leurs employés chargés (évite le N+1). */
    @Query("SELECT DISTINCT pe FROM ProjetEntreprise pe LEFT JOIN FETCH pe.employes LEFT JOIN FETCH pe.domaine")
    List<ProjetEntreprise> findAllWithEmployesAndDomaine();
}
