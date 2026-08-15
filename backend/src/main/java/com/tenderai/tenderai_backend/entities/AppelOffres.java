package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import com.tenderai.tenderai_backend.enums.StatutTraitement;

@Entity
@Table(name="appel_offres")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppelOffres {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_appel_offres")
    private Long idAppelOffres;

    @Column(name = "reference", nullable = false, unique = true, length = 100)
    private String reference;

    @Column(name = "titre", nullable = false, length = 255)
    private String titre;

    @Column(name = "organisme_client", nullable = false, length = 255)
    private String organismeClient;

    @Column(name = "date_limite_reponse", nullable = false)
    private LocalDate dateLimiteReponse;

    @Column(name = "date_televersement", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime dateTeleversement = LocalDateTime.now();

    @Column(name = "budget_estime", precision = 15, scale = 2)
    private BigDecimal budgetEstime;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 3)
    @Builder.Default
    private StatutTraitement statut = StatutTraitement.TEL;

    @Column(name = "contenu_document", nullable = false)
    private byte[] contenuDocument;

    @Column(name = "nom_fichier_original", nullable = false, length = 255)
    private String nomFichierOriginal;

    @Column(name = "content_type", nullable = false, length = 150)
    private String contentType;

    @Column(name = "traite_par", nullable = false, length = 100)
    private String traitePar;

    @Column(name = "cree_par", nullable = false, length = 100)
    private String creePar;

    @Column(name="matrice_conformite_json",columnDefinition = "TEXT")
    private String matriceConformiteJson;





}
