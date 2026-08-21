package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Certificat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CertificatRepository extends JpaRepository<Certificat, Long> {

    List<Certificat> findByIdEmploye(Long idEmploye);

    // Candidats a envoyer a /compare : uniquement les certificats encore valides
    // (implemente la meme regle que Certificat.estValide(), cote requete)
    @Query("SELECT c FROM Certificat c WHERE LOWER(c.nom) LIKE LOWER(CONCAT('%', :motCle, '%')) " +
            "AND (c.dateExpiration IS NULL OR c.dateExpiration >= CURRENT_DATE)")
    List<Certificat> rechercherValides(@Param("motCle") String motCle);
}