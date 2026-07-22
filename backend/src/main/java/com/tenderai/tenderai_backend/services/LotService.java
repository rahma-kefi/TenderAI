package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.LotCreationRequest;
import com.tenderai.tenderai_backend.dto.LotResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.entities.Lot;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import com.tenderai.tenderai_backend.repositories.LotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class LotService {

    private final LotRepository lotRepository;
    private final AppelOffresRepository appelOffresRepository;

    public LotService(LotRepository lotRepository, AppelOffresRepository appelOffresRepository) {
        this.lotRepository = lotRepository;
        this.appelOffresRepository = appelOffresRepository;
    }

    public LotResponse creer(Long idAppelOffres, LotCreationRequest requete) {
       /* AppelOffres appelOffres = appelOffresRepository.findById(idAppelOffres)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : " + idAppelOffres));
*/
        Lot lot = Lot.builder()
                .idAppelOffres(idAppelOffres)
                .numero(requete.numero())
                .intitule(requete.intitule())
                .build();

        return toResponse(lotRepository.save(lot));
    }

    @Transactional(readOnly = true)
    public List<LotResponse> listerParAppelOffres(Long idAppelOffres) {
        return lotRepository.findByAppelOffresIdAppelOffres(idAppelOffres)
                .stream().map(this::toResponse).toList();
    }

    private LotResponse toResponse(Lot l) {
        return new LotResponse(l.getIdLot(), l.getNumero(), l.getIntitule(), l.getIdAppelOffres());
    }
}
