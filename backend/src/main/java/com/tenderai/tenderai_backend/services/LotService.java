package com.tenderai.tenderai_backend.services;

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
    private final AuditService auditService;

    public LotService(LotRepository lotRepository, AppelOffresRepository appelOffresRepository,
                      LotMapper lotMapper, AppelOffresService appelOffresService, AuditService auditService) {
        this.lotRepository = lotRepository;
        this.appelOffresRepository = appelOffresRepository;
        this.lotMapper = lotMapper;
        this.appelOffresService = appelOffresService;
        this.auditService = auditService;
    }


    @Transactional(readOnly = true)
    public List<LotResponse> listerParAppelOffres(Long idAppelOffres) {
        return lotRepository.findByAppelOffresIdAppelOffres(idAppelOffres)
                .stream().map(lotMapper::toResponse).toList();
    }

    public Lot creerDepuisExtraction(Long idAppelOffre,String intitule, String numero, Integer pageDebut,
                                     Integer pageFin){
        AppelOffres ao= getAppelOffresOuLeve(idAppelOffre);
        Lot lot= Lot.builder().
                appelOffres(ao).
                idAppelOffres(ao.getIdAppelOffres()).
                numero(numero).
                intitule(intitule).
                pageDebut(pageDebut).
                pageFin(pageFin).build();
        Lot sauvegarde=lotRepository.save(lot);
        auditService.enregistrer("Lot", sauvegarde.getIdLot(),"ENREGISTRER",null,null,"Extraction IA : " + intitule);
        return sauvegarde;
    }


    private AppelOffres getAppelOffresOuLeve(Long id) {
        return appelOffresRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : " + id));
    }

}
