package com.tenderai.tenderai_backend.entities;

import com.tenderai.tenderai_backend.common.Auditable;
import com.tenderai.tenderai_backend.enums.OrigineDonnee;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="jalon")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Jalon  {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column(name="id_jalon")
    private Long idJalon;

    private Long idAppelOffres;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idAppelOffres",referencedColumnName="id_appel_offres", insertable = false,updatable = false)
    private AppelOffres appelOffres;

    @Column(name="libelle", nullable = false, length = 255)
    private String libelle;

    // LocalDate : date metier (juste le jour), correspond a la colonne SQL DATE.
    @Column(name = "date_prevue")
    private LocalDate datePrevue;

    @Enumerated(EnumType.STRING)
    @Column(name="origine", nullable = false)
    private OrigineDonnee origine;

    @Column(name="page_source")
    private Integer pageSource;

    @Enumerated(EnumType.STRING)
    @Column(name="statut_validation", nullable = false)
    private StatutValidation statutValidation;

    @Column(name = "date_creation", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime dateCreation = LocalDateTime.now();


    @Column(name="traite_par")
    private String traitePar;

}
