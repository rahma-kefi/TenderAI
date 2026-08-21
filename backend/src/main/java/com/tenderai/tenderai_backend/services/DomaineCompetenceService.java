package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.DomaineCompetenceRequest;
import com.tenderai.tenderai_backend.dto.DomaineCompetenceResponse;
import com.tenderai.tenderai_backend.entities.DomaineCompetence;
import com.tenderai.tenderai_backend.mappers.DomaineCompetenceMapper;
import com.tenderai.tenderai_backend.repositories.DomaineCompetenceRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DomaineCompetenceService {
    private final DomaineCompetenceRepository repository;
    private final DomaineCompetenceMapper mapper;

    public DomaineCompetenceService(DomaineCompetenceRepository repository, DomaineCompetenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public DomaineCompetenceResponse creer(DomaineCompetenceRequest req) {
        DomaineCompetence e = mapper.toEntity(req);
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    public List<DomaineCompetenceResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
