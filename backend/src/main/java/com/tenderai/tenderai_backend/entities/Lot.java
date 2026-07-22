package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="lot")
@Data
public class Lot {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column(name="id_lot")
    private Long idLot;

    @Column(name="numero")
    private String numero;

    @Column(name="intitulé")
    private String intitulé;
}
