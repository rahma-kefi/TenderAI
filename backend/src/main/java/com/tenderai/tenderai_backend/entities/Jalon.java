package com.tenderai.tenderai_backend.entities;

import com.tenderai.tenderai_backend.enums.OrigineDonnee;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;

import java.time.LocalDateTime;

@Entity
@Table(name="jalon")
@Data
public class Jalon {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column(name="id_jalon")
    private Long idJalon;

    @Column(name="libelle")
    private String libelle;

    @CreatedDate
    @Column(name = "date_prevu", nullable = false, updatable = false)
    private LocalDateTime datePrevu;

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
