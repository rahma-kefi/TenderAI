package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.LigneMatriceDto;
import com.tenderai.tenderai_backend.dto.MatriceConformiteResponse;
import com.tenderai.tenderai_backend.exception.ServiceIndisponibleException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class MatriceConformiteService {

    private static final Logger log = LoggerFactory.getLogger(MatriceConformiteService.class);
    private static final String INSTANCE_NAME = "fastapiExtraction";

    private final WebClient iaWebClient;
    private final AppelOffresService appelOffresService;

    public MatriceConformiteService(WebClient iaWebClient, AppelOffresService appelOffresService) {
        this.iaWebClient = iaWebClient;
        this.appelOffresService = appelOffresService;
    }

    @CircuitBreaker(name = INSTANCE_NAME, fallbackMethod = "genererMatriceFallback")
    @Retry(name = INSTANCE_NAME, fallbackMethod = "genererMatriceFallback")
    public MatriceConformiteResponse genererMatrice(Long appelOffresId) {
        log.info("[Matrice] Début génération pour AO id={}", appelOffresId);

        byte[] pdfBytes = appelOffresService.telechargerDocumentInterne(appelOffresId);

        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        bodyBuilder.part("file", pdfBytes).filename("document.pdf").contentType(MediaType.APPLICATION_PDF);
        bodyBuilder.part("appel_offres_id", appelOffresId);

        MatriceConformiteResponse response = iaWebClient.post()
                .uri("/matrice-conformite")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .bodyValue(bodyBuilder.build())
                .retrieve()
                .bodyToMono(MatriceConformiteResponse.class)
                .block();

        if (response == null) {
            throw new ServiceIndisponibleException("Le service IA a retourné une réponse vide pour la matrice");
        }

        log.info("[Matrice] Génération terminée pour AO id={} : score {}%", appelOffresId, response.scoreConformite());
        return response;
    }

    public MatriceConformiteResponse genererMatriceFallback(Long appelOffresId, Throwable cause) {
        log.error("[Matrice] Fallback activé pour AO id={} — cause : {}", appelOffresId, cause.getMessage());

        if (cause instanceof WebClientResponseException wcre) {
            log.error("[Matrice] Détail de l'erreur du service IA : {}", wcre.getResponseBodyAsString());
            throw new ServiceIndisponibleException(
                    "Le service IA a retourné une erreur HTTP " + wcre.getStatusCode() +
                            " lors de la génération de la matrice pour l'AO " + appelOffresId + ". Vérifiez que le document existe.");
        }

        throw new ServiceIndisponibleException(
                "Le service IA est indisponible pour générer la matrice de l'AO " + appelOffresId +
                        ". Veuillez réessayer dans quelques instants. (Cause: " + cause.getMessage() + ")");
    }

    public byte[] exporterMatriceExcel(MatriceConformiteResponse matrice) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Matrice de Conformité");

            // Style pour l'en-tête
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            // Style de base
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);
            dataStyle.setWrapText(true);

            // Style global d'en-tête (Score)
            Row scoreRow = sheet.createRow(0);
            Cell scoreCell = scoreRow.createCell(0);
            scoreCell.setCellValue("Score de Conformité : " + matrice.scoreConformite() + "%");
            CellStyle scoreStyle = workbook.createCellStyle();
            Font scoreFont = workbook.createFont();
            scoreFont.setBold(true);
            scoreFont.setFontHeightInPoints((short) 14);
            scoreStyle.setFont(scoreFont);
            scoreCell.setCellStyle(scoreStyle);

            // Création de l'en-tête des colonnes
            String[] columns = {"Catégorie", "Exigence", "Niveau", "Conformité", "Justification", "Action Requise", "Page Source"};
            Row headerRow = sheet.createRow(2);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            // Remplissage des données
            int rowIdx = 3;
            for (LigneMatriceDto ligne : matrice.lignes()) {
                Row row = sheet.createRow(rowIdx++);
                
                Cell c0 = row.createCell(0); c0.setCellValue(ligne.categorie()); c0.setCellStyle(dataStyle);
                Cell c1 = row.createCell(1); c1.setCellValue(ligne.libelle()); c1.setCellStyle(dataStyle);
                Cell c2 = row.createCell(2); c2.setCellValue(ligne.niveau()); c2.setCellStyle(dataStyle);
                Cell c3 = row.createCell(3); c3.setCellValue(ligne.conformite()); c3.setCellStyle(dataStyle);
                Cell c4 = row.createCell(4); c4.setCellValue(ligne.justification()); c4.setCellStyle(dataStyle);
                Cell c5 = row.createCell(5); c5.setCellValue(ligne.action_requise()); c5.setCellStyle(dataStyle);
                Cell c6 = row.createCell(6); c6.setCellValue(ligne.page_source()); c6.setCellStyle(dataStyle);
            }

            // Ajustement automatique des colonnes
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
                if (sheet.getColumnWidth(i) > 20000) {
                    sheet.setColumnWidth(i, 20000); // Limite la largeur max pour les longs textes
                }
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("Erreur lors de la génération de l'Excel de matrice", e);
            throw new RuntimeException("Impossible de générer le fichier Excel", e);
        }
    }
}
