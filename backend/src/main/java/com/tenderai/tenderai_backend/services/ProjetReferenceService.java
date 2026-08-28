package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.ProjetReferenceRequest;
import com.tenderai.tenderai_backend.dto.ProjetReferenceResponse;
import com.tenderai.tenderai_backend.entities.ProjetReference;
import com.tenderai.tenderai_backend.mappers.ProjetReferenceMapper;
import com.tenderai.tenderai_backend.repositories.ProjetRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ProjetReferenceService {
    private final ProjetRepository repository;
    private final ProjetReferenceMapper mapper;

    public ProjetReferenceService(ProjetRepository repository, ProjetReferenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public ProjetReferenceResponse creer(ProjetReferenceRequest req) {
        ProjetReference e = mapper.toEntity(req);
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    public List<ProjetReferenceResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
