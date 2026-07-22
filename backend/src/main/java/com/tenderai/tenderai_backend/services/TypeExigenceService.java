package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.TypeExigenceResponse;
import com.tenderai.tenderai_backend.entities.TypeExigence;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.repositories.TypeExigenceRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TypeExigenceService {
    private final TypeExigenceRepository typeExigenceRepository;

    public  TypeExigenceService(TypeExigenceRepository typeExigenceRepository){
        this.typeExigenceRepository=typeExigenceRepository;
    }

    public List<TypeExigenceResponse> listerTous() {
        return typeExigenceRepository.findAll().stream()
                .map(t -> new TypeExigenceResponse(t.getIdTypeExigence(), t.getCode(), t.getLibelle()))
                .toList();
    }

    public TypeExigenceResponse rechercherParCode(String code) {
        TypeExigence type = typeExigenceRepository.findByCode(code)
                .orElseThrow(() -> new RessourceIntrouvableException("TypeExigence introuvable pour le code : " + code));
        return new TypeExigenceResponse(type.getIdTypeExigence(), type.getCode(), type.getLibelle());
    }

}


