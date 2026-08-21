package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.EmployeCompetenceRequest;
import com.tenderai.tenderai_backend.dto.EmployeCompetenceResponse;
import com.tenderai.tenderai_backend.entities.EmployeCompetence;
import com.tenderai.tenderai_backend.mappers.EmployeCompetenceMapper;
import com.tenderai.tenderai_backend.repositories.EmployeCompetenceRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class EmployeCompetenceService {
    private final EmployeCompetenceRepository repository;
    private final EmployeCompetenceMapper mapper;

    public EmployeCompetenceService(EmployeCompetenceRepository repository, EmployeCompetenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public EmployeCompetenceResponse creer(EmployeCompetenceRequest req) {
        EmployeCompetence e = mapper.toEntity(req);
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    public List<EmployeCompetenceResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
