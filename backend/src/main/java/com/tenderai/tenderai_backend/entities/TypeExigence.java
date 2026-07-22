package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="type_exigence")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TypeExigence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_type_exigence")
    private Long idTypeExigence;

    @Column(name="code",nullable = false,unique = true)
    private String code;

    @Column(name="libelle",nullable=false)
    private String libelle;


}
