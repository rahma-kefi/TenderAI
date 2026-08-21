package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.CategorieCompetenceRequest;
import com.tenderai.tenderai_backend.dto.CategorieCompetenceResponse;
import com.tenderai.tenderai_backend.entities.CategorieCompetence;
import com.tenderai.tenderai_backend.mappers.CategorieCompetenceMapper;
import com.tenderai.tenderai_backend.repositories.CategorieCompetenceRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CategorieCompetenceService {
    private final CategorieCompetenceRepository repository;
    private final CategorieCompetenceMapper mapper;

    public CategorieCompetenceService(CategorieCompetenceRepository repository, CategorieCompetenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public CategorieCompetenceResponse creer(CategorieCompetenceRequest req) {
        CategorieCompetence e = mapper.toEntity(req);
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    public List<CategorieCompetenceResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
