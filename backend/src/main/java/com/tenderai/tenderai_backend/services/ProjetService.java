package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.ProjetRequest;
import com.tenderai.tenderai_backend.dto.ProjetResponse;
import com.tenderai.tenderai_backend.entities.Projet;
import com.tenderai.tenderai_backend.mappers.ProjetMapper;
import com.tenderai.tenderai_backend.repositories.ProjetRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ProjetService {
    private final ProjetRepository repository;
    private final ProjetMapper mapper;

    public ProjetService(ProjetRepository repository, ProjetMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public ProjetResponse creer(ProjetRequest req) {
        Projet e = mapper.toEntity(req);
        e = repository.save(e);
        return mapper.toResponse(e);
    }

    public List<ProjetResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
