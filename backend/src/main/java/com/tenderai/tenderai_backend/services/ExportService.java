package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.ExigenceResponse;
import com.tenderai.tenderai_backend.dto.JalonResponse;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

@Service
public class ExportService {

    private final ExigenceService exigenceService;
    private final JalonService jalonService;

    public ExportService(ExigenceService exigenceService, JalonService jalonService) {
        this.exigenceService = exigenceService;
        this.jalonService = jalonService;
    }

    public byte[] exporterCsv(Long idAppelOffres) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintWriter writer = new PrintWriter(buffer, true, StandardCharsets.UTF_8)) {
            writer.println("Type;Libelle;Description;Niveau;Statut;Origine;PageSource");
            for (ExigenceResponse e : exigenceService.listerParAppelOffres(idAppelOffres)) {
                writer.printf("%s;%s;%s;%s;%s;%s;%s%n",
                        e.type().libelle(), nettoyer(e.libelle()), nettoyer(e.description()),
                        e.niveau().description(), e.statutValidation(), e.origine(), e.pageSource());
            }
            writer.println();
            writer.println("Jalon;DatePrevue;Statut;Origine;PageSource");
            for (JalonResponse j : jalonService.listerParAppelOffres(idAppelOffres)) {
                writer.printf("%s;%s;%s;%s;%s%n",
                        nettoyer(j.libelle()), j.datePrevue(), j.statutValidation(), j.origine(), j.pageSource());
            }
        }
        return buffer.toByteArray();
    }

    private String nettoyer(String valeur) {
        return valeur == null ? "" : valeur.replace(";", ",").replace("\n", " ");
    }
}