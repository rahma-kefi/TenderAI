package com.tenderai.tenderai_backend.entities;

import com.tenderai.tenderai_backend.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.sql.Date;
import java.time.LocalDate;

@Entity
@Table(name = "exigence")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Exigence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_exigence")
    private Long idExigence;

    private Long idAppelOffres;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idAppelOffres",referencedColumnName="id_appel_offres", insertable = false,updatable = false)
    private AppelOffres appelOffres;

    private Long idLot;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idLot",referencedColumnName="id_lot", insertable = false,updatable = false)
    private Lot lot;

    private Long idTypeExigence;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idTypeExigence",referencedColumnName="id_type_exigence", insertable = false,updatable = false)
    private TypeExigence type;

    @Column(name = "libelle", nullable = false, length = 255)
    private String libelle;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    private long idNiveau;
    @ManyToOne
    @JoinColumn(name = "idNiveau",referencedColumnName="id_niveau", insertable = false,updatable = false)
    private Niveau niveau;

    @Enumerated(EnumType.STRING)
    @Column(name = "origine", nullable = false, length = 20)
    private OrigineDonnee origine;

    @Column(name = "page_source")
    private Integer pageSource;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Date dateCreation ;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_validation", nullable = false, length = 3)
    private StatutValidation statutValidation;

    @Column(name = "traite_par")
    private String traitePar;

    @PrePersist
    protected void onCreate() {
        if (this.dateCreation == null) {
            this.dateCreation = Date.valueOf(LocalDate.now());
        }
    }
}