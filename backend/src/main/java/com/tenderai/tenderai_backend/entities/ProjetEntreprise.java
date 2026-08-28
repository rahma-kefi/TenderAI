package com.tenderai.tenderai_backend.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name="projet_entreprise")
public class ProjetEntreprise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_projet_entreprise")
    private Long idProjetEntreprise;

    @Column(name = "titre", nullable = false)
    private String titre;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "id_domaine")
    private Long idDomaine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_domaine", referencedColumnName = "id_domaine", insertable = false, updatable = false)
    private Domaine domaine;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "projet_entreprise_employe",
        joinColumns = @JoinColumn(name = "id_projet_entreprise"),
        inverseJoinColumns = @JoinColumn(name = "id_employe")
    )
    private Set<Employe> employes;
}
