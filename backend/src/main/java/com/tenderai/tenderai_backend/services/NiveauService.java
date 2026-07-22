package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.NiveauResponse;
import com.tenderai.tenderai_backend.entities.Niveau;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.repositories.NiveauRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class NiveauService {
    private final NiveauRepository niveauRepository;

    public NiveauService(NiveauRepository niveauRepository){
        this.niveauRepository=niveauRepository;
    }

    public List<NiveauResponse> listerTous() {
        return niveauRepository.findAll().stream()
                .sorted(Comparator.comparing(com.tenderai.tenderai_backend.entities.Niveau::getValeur))
                .map(n -> new NiveauResponse(n.getIdNiveau(), n.getValeur(), n.getDescription()))
                .toList();
    }

    public NiveauResponse rechercherParValeur(Integer valeur) {
        Niveau niveau = niveauRepository.findByValeur(valeur)
                .orElseThrow(() -> new RessourceIntrouvableException("Niveau introuvable pour la valeur : " + valeur));
        return new NiveauResponse(niveau.getIdNiveau(), niveau.getValeur(), niveau.getDescription());
    }
}
