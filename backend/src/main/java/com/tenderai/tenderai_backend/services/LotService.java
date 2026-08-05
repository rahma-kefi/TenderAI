package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.LotCreationRequest;
import com.tenderai.tenderai_backend.dto.LotResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.entities.Lot;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.mappers.LotMapper;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import com.tenderai.tenderai_backend.repositories.LotRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class LotService {

    private final LotRepository lotRepository;
    private final AppelOffresRepository appelOffresRepository;
    private final LotMapper lotMapper;
    private final AppelOffresService appelOffresService;

    public LotService(LotRepository lotRepository, AppelOffresRepository appelOffresRepository,
                      LotMapper lotMapper, AppelOffresService appelOffresService) {
        this.lotRepository = lotRepository;
        this.appelOffresRepository = appelOffresRepository;
        this.lotMapper = lotMapper;
        this.appelOffresService = appelOffresService;
    }

    public LotResponse creer(Long idAppelOffres, LotCreationRequest requete, Authentication auth) {
        AppelOffres appelOffres = appelOffresRepository.findById(idAppelOffres)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : " + idAppelOffres));

        appelOffresService.verifierProprietaire(appelOffres, auth);

        Lot lot=lotMapper.toEntity(requete);
        lot.setAppelOffres(appelOffres);

        Lot sauvegardee = lotRepository.save(lot);
        return lotMapper.toResponse(sauvegardee);
    }

    @Transactional(readOnly = true)
    public List<LotResponse> listerParAppelOffres(Long idAppelOffres) {
        return lotRepository.findByAppelOffresIdAppelOffres(idAppelOffres)
                .stream().map(lotMapper::toResponse).toList();
    }


}
