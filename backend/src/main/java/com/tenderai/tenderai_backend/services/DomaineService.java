package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.DomaineRequest;
import com.tenderai.tenderai_backend.dto.DomaineResponse;
import com.tenderai.tenderai_backend.entities.Domaine;
import com.tenderai.tenderai_backend.mappers.DomaineMapper;
import com.tenderai.tenderai_backend.repositories.DomaineCompetenceRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DomaineService {
    private final DomaineCompetenceRepository repository;
    private final DomaineMapper mapper;

    public DomaineService(DomaineCompetenceRepository repository, DomaineMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public DomaineResponse creer(DomaineRequest req) {
        Domaine e = mapper.toEntity(req);
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    public List<DomaineResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
