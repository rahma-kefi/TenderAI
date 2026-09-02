package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.Competence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CompetenceRepository extends JpaRepository<Competence, Long> {

    Optional<Competence> findByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCase(String nom);

    // Pre-filtrage deterministe avant envoi des candidats a /compare (FastAPI)
    List<Competence> findByNomContainingIgnoreCase(String motCle);

    /**
     * Renvoie toutes les compétences avec la liste des employés associés,
     * en un seul JOIN SQL. On charge d'abord toutes les compétences, puis
     * on résout les liaisons dans la couche service pour éviter le problème N+1.
     */
    @Query("""
            SELECT c FROM Competence c
            LEFT JOIN FETCH c.categorie
            """)
    List<Competence> findAllWithCategorie();
}