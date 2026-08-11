package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="lot")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Lot {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column(name="id_lot")
    private Long idLot;

    private Long idAppelOffres;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idAppelOffres",referencedColumnName="id_appel_offres", insertable = false,updatable = false)
    private AppelOffres appelOffres;

    @Column(name="numero", nullable = false, length = 50)
    private String numero;

    @Column(name="intitule", nullable = false, length = 255)
    private String intitule;

    @Column(name="page_source_debut",nullable = false)
    private Integer pageDebut;

    @Column(name="page_source_fin",nullable = false)
    private Integer pageFin;
}
