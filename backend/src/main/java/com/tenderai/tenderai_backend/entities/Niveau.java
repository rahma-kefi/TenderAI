package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name="niveau")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Niveau {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_niveau")
    private Long idNiveau;

    @Column(name="valeur",nullable = false,unique = true)
    private Integer valeur;

    @Column(name="description",nullable = false)
    private String description;
}
