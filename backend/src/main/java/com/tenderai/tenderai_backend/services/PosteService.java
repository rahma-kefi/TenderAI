package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.PosteRequest;
import com.tenderai.tenderai_backend.dto.PosteResponse;
import com.tenderai.tenderai_backend.entities.Poste;
import com.tenderai.tenderai_backend.mappers.PosteMapper;
import com.tenderai.tenderai_backend.repositories.PosteRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class PosteService {
    private final PosteRepository repository;
    private final PosteMapper mapper;

    public PosteService(PosteRepository repository, PosteMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public PosteResponse creer(PosteRequest req) {
        Poste p = mapper.toEntity(req);
        p = repository.save(p);
        return mapper.toResponse(p);
    }

    public List<PosteResponse> listerTous() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
