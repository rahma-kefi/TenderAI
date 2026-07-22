package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.domain.Auditable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name="audit")
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Audit  {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column(name="id_audit")
    private Long idAudit;

    @Column(name="nom_entite",nullable = false)
    private String nomEntite;

    @Column(name="id_entite",nullable = false)
    private Long idEntite;

    @Column(name="action",nullable = false)
    private String action;

    @Column(name="champ_modifie")
    private String champModifie;

    @Column(name="ancienne_valeur")
    private String ancienneValeur;

    @Column(name="nouvelle_valeur")
    private String nouvelleValeur;

    @Column(name="utilisateur",nullable = false)
    private String utilisateur;

    // Rempli automatiquement a l'insertion par AuditingEntityListener (@EnableJpaAuditing)
    @CreatedDate
    @Column(name = "date_action", nullable = false, updatable = false)
    private LocalDateTime dateAction;

}
