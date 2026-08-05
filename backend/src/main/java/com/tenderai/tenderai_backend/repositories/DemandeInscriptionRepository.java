package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.DemandeInscription;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DemandeInscriptionRepository extends JpaRepository<DemandeInscription,Long> {


    Optional<DemandeInscription> findDemandeInscriptionsByUsername(String username);


    List<DemandeInscription> findByStatutValidationOrderByDateCreationAsc(StatutValidation statutValidation);

    Optional<DemandeInscription> findDemandeInscriptionsByEmail( String email);

    Optional<DemandeInscription> findDemandeInscriptionsByIdDemande(Long idDemande);
}
