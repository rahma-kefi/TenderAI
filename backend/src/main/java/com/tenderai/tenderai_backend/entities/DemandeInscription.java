package com.tenderai.tenderai_backend.entities;

import com.tenderai.tenderai_backend.enums.Role;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@Table(name="demande_inscription")
public class DemandeInscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_demande")
    private Long idDemande;

    @Column(name="nom",nullable = false)
    private String nom;

    @Column(name="prenom",nullable = false)
    private String prenom;

    @Column(name="email",nullable = false, unique = true)
    private String email;

    @Column(name="username",nullable = false,unique = true)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(name="role_demande", nullable = false)
    private Role role;

    @Column(name="date_creation",nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Enumerated(EnumType.STRING)
    @Column(name="statut",nullable = false)
    private StatutValidation statutValidation;

    @Column(name="raison_rejet") //au cas de rejet de demande
    private String raisonRejet;

    @Column(name="date_traitement",nullable = false,updatable = false)
    private LocalDateTime dateTraitement;

    @Column(name = "traite_par")
    private String traitePar;


}
