package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.entities.DemandeInscription;
import com.tenderai.tenderai_backend.enums.Role;
import com.tenderai.tenderai_backend.enums.StatutValidation;

import java.time.LocalDateTime;

public record DemandeInscriptionResponse(
        Long idDemande,
        String nom,
        String prenom,
        String email,
        String username,
        Role role,
        LocalDateTime dateCreation,
        StatutValidation statutValidation,
        String raisonRejet,
        LocalDateTime dateTraitement,
        String traite_par
) {
}