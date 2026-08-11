package com.tenderai.tenderai_backend.dto;

public record LotResponse(
        Long idLot,
        String numero,
        String intitule,
        Long idAppelOffres,
        Integer pageDebut,
        Integer pageFin
) {}
