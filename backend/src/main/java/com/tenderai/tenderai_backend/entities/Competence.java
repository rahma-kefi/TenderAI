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
@Table(name="competence")
public class Competence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_competence")
    private Long idCompetence;

    @Column(name="nom")
    private String nom;

    private Long idCategorie;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="idCategorie", referencedColumnName="id_categorie", insertable=false, updatable=false)
    private CategorieCompetence categorie;
}
