package com.tenderai.tenderai_backend.dto;

import java.util.Set;

public record ProjetEntrepriseRequest(
        String titre,
        String description,
        Long idDomaine,
        Set<Long> idEmployes
) {}
