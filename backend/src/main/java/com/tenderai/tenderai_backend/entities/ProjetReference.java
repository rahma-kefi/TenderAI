package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name="projet_reference")
public class ProjetReference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id")
    private Long idprojet;

    @Column(name="nom",nullable = false)
    private String titre;

    private Long idEmploye;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idEmploye",referencedColumnName = "id_employe", nullable = false,insertable = false,updatable = false)
    private Employe employe;


    private Long idDomaine;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idDomaine",referencedColumnName = "id_domaine", nullable = false,insertable = false,updatable = false)
    private Domaine domaine;

    @Column(name="description",columnDefinition = "TEXT")
    private String description;
}
