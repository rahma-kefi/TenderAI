package com.tenderai.tenderai_backend.entities;

import com.tenderai.tenderai_backend.enums.*;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name="exigence")
@EntityListeners(AuditingEntityListener.class)
@Data
public class Exigence {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="id_exigence")
    private Long idExigence;

    @Enumerated(EnumType.STRING)
    @Column(name="type_exigence")
    private TypeExigence type;

    @Column(name="libelle")
    private String libelle;

    @Column(name="description")
    private String description;

    @Column(name="niveau")
    private int niveau;

    @Enumerated(EnumType.STRING)
    @Column(name="origine")
    private OrigineDonnee origine;

    @Column(name="page_source")
    private int pageSource;

    @Enumerated(EnumType.STRING)
    @Column(name="statut_validation")
    private StatutValidation statutValidation;

    @Column(name="traite_par")
    private String traitePar;

    @CreatedDate
    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;
}
