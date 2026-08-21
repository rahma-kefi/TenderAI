package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
@Table(name = "domaine_competence")
//pour l'entreprise
public class DomaineCompetence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_domaine")
    private Long idDomaine;

    @Column(name = "nom", nullable = false, unique = true)
    private String nom;

    @Column(name = "annees_experience", nullable = false)
    private Integer anneesExperience;
}