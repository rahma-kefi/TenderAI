package com.tenderai.tenderai_backend.repositories;

import com.tenderai.tenderai_backend.entities.TypeExigence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TypeExigenceRepository extends JpaRepository<TypeExigence,Long> {
    Optional<TypeExigence> findByCode(String code);
}
