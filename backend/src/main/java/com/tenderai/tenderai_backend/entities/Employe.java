package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name="employe")
public class Employe {
    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    @Column(name="id_employe")
    private Long idEmploye;

    @Column(name="nom", nullable = false)
    private String nom;

    @Column(name="prenom", nullable = false)
    private String prenom;

    @Column(name="id_poste")
    private Long idPoste;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_poste", referencedColumnName = "id_poste",insertable = false, updatable = false)
    private Poste poste;

    @Column(name="annees_experience",nullable = false)
    private Integer anneesExperience;
}
