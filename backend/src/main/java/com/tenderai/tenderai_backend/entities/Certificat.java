package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Date;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name="certificat")
public class Certificat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_certificat")
    private Long idCertificat;

    @Column(name="id_employe")
    private Long idEmploye;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="id_employe", referencedColumnName = "id_employe", insertable = false, updatable = false)
    private Employe employe;

    @Column(name="nom", nullable = false)
    private String nom;

    @Column(name="organisme", nullable = false)
    private String organisme;

    @Column(name="date_expiration")
    private LocalDate dateExpiration;

}
