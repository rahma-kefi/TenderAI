package com.tenderai.tenderai_backend.entities;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "employe_competence")
@IdClass(EmployeCompetence.EmployeCompetenceId.class)
public class EmployeCompetence {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeCompetenceId implements Serializable {
        private Long idEmploye;
        private Long idCompetence;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            EmployeCompetenceId that = (EmployeCompetenceId) o;
            return Objects.equals(idEmploye, that.idEmploye) &&
                   Objects.equals(idCompetence, that.idCompetence);
        }

        @Override
        public int hashCode() {
            return Objects.hash(idEmploye, idCompetence);
        }
    }

    @Id
    @Column(name = "id_employe")
    private Long idEmploye;

    @Id
    @Column(name = "id_competence")
    private Long idCompetence;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_competence", referencedColumnName = "id_competence", insertable = false, updatable = false)
    private Competence competence;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_employe", referencedColumnName = "id_employe", insertable = false, updatable = false)
    private Employe employe;

    @Column(name = "niveau_maitrise", nullable = false)
    private Integer niveauMaitrise; // echelle fixe 1 a 5
}
