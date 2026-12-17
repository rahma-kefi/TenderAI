package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.LigneMatriceDto;
import com.tenderai.tenderai_backend.dto.MatriceConformiteResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.entities.Certificat;
import com.tenderai.tenderai_backend.entities.Employe;
import com.tenderai.tenderai_backend.entities.Exigence;
import com.tenderai.tenderai_backend.entities.ProjetEntreprise;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import com.tenderai.tenderai_backend.repositories.*;
import com.tenderai.tenderai_backend.exception.ServiceIndisponibleException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;       // AJOUT : fusion de cellules (bandeau score)
import org.apache.poi.xssf.usermodel.XSSFCellStyle;   // AJOUT : style XSSF (couleurs RGB)
import org.apache.poi.xssf.usermodel.XSSFColor;        // AJOUT : couleur RGB personnalisée
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class MatriceConformiteService {

    private static final Logger log = LoggerFactory.getLogger(MatriceConformiteService.class);
    private static final String INSTANCE_NAME = "fastapiExtraction";

    private final WebClient iaWebClient;
    private final AppelOffresService appelOffresService;
    private final com.tenderai.tenderai_backend.repositories.AppelOffresRepository appelOffresRepository;
    private final ObjectMapper objectMapper;
    private final EmployeRepository employeRepository;
    private final EmployeCompetenceRepository employeCompetenceRepository;
    private final CertificatRepository certificatRepository;
    private final DomaineCompetenceRepository domaineCompetenceRepository;
    private final ProjetRepository projetRepository;
    private final ProjetEntrepriseRepository projetEntrepriseRepository;
    private final CertificatService certificatService;
    private final AuditService auditService;
    private final ExigenceRepository exigenceRepository;
    private final boolean ragActive;   // tenderai.rag.enabled : true = matrice par RAG, false = ancien comportement

    public MatriceConformiteService(WebClient iaWebClient, AppelOffresService appelOffresService,
                                    com.tenderai.tenderai_backend.repositories.AppelOffresRepository appelOffresRepository,
                                    ObjectMapper objectMapper, EmployeRepository employeRepository,
                                    EmployeCompetenceRepository employeCompetenceRepository,
                                    CertificatRepository certificatRepository,
                                    DomaineCompetenceRepository domaineCompetenceRepository,
                                    ProjetRepository projetRepository,
                                    ProjetEntrepriseRepository projetEntrepriseRepository,
                                    CertificatService certificatService, AuditService auditService,
                                    ExigenceRepository exigenceRepository,
                                    @Value("${tenderai.rag.enabled:false}") boolean ragActive) {
        this.iaWebClient = iaWebClient;
        this.appelOffresService = appelOffresService;
        this.appelOffresRepository = appelOffresRepository;
        this.objectMapper = objectMapper;
        this.employeRepository = employeRepository;
        this.employeCompetenceRepository = employeCompetenceRepository;
        this.certificatRepository = certificatRepository;
        this.domaineCompetenceRepository = domaineCompetenceRepository;
        this.projetRepository = projetRepository;
        this.projetEntrepriseRepository = projetEntrepriseRepository;
        this.certificatService = certificatService;
        this.auditService = auditService;
        this.exigenceRepository = exigenceRepository;
        this.ragActive = ragActive;
    }


    private String construireProfilEntreprise() {
        // 1. Grouper les employés par l'intitulé de leur poste
        List<Employe> tousLesEmployes = employeRepository.findAll();
        Map<String, List<com.tenderai.tenderai_backend.entities.Employe>> employesParPoste = tousLesEmployes.stream()
                .collect(java.util.stream.Collectors.groupingBy(e -> e.getPoste() != null ? e.getPoste().getIntitule() : "Non assigné"));

        // 2. Construire une synthèse consolidée pour chaque poste
        List<Map<String, Object>> syntheseParPoste = employesParPoste.entrySet().stream()
                .map(entry -> {
                    String poste = entry.getKey();
                    List<com.tenderai.tenderai_backend.entities.Employe> employesDuPoste = entry.getValue();

                    int effectifTotal = employesDuPoste.size();

                    int maxExperience = employesDuPoste.stream()
                            .mapToInt(e -> e.getAnneesExperience() != null ? e.getAnneesExperience() : 0)
                            .max().orElse(0);

                    java.util.Set<String> competencesUniques = new java.util.HashSet<>();
                    java.util.Set<String> certificatsUniques = new java.util.HashSet<>();

                    for (Employe e : employesDuPoste) {
                        employeCompetenceRepository.findByIdEmploye(e.getIdEmploye()).forEach(ec ->
                                competencesUniques.add(ec.getCompetence().getNom() + " (niv " + ec.getNiveauMaitrise() + "/5)")
                        );

                        certificatRepository.findByIdEmploye(e.getIdEmploye()).stream()
                                .filter(certificatService::estValide)
                                .forEach(c -> certificatsUniques.add(c.getNom() + " - " + c.getOrganisme()));
                    }

                    return Map.<String, Object>of(
                            "poste", poste,
                            "effectif_disponible", effectifTotal,
                            "experience_max_annees", maxExperience,
                            "competences_couvertes", competencesUniques,
                            "certifications_actives", certificatsUniques
                    );
                })
                .toList();

        // 3. Domaines d'expertise avec comptage des projets réels de l'entreprise
        List<Map<String, Object>> domaines = domaineCompetenceRepository.findAll().stream()
                .map(d -> Map.<String, Object>of(
                        "domaine", d.getNom(),
                        "anneesExperience", d.getAnneesExperience(),
                        "nombreProjets", projetRepository.countByIdDomaine(d.getIdDomaine()),
                        "nombreProjetsEntreprise", projetEntrepriseRepository.countByIdDomaine(d.getIdDomaine())
                ))
                .toList();

        // 4. Projets réalisés par l'entreprise avec leur équipe et compétences
        List<Map<String, Object>> projetsRealises = projetEntrepriseRepository.findAllWithEmployesAndDomaine()
                .stream()
                .map(pe -> {
                    String nomDomaine = pe.getDomaine() != null ? pe.getDomaine().getNom() : "Non spécifié";

                    java.util.Set<String> competencesEquipe = new java.util.HashSet<>();
                    if (pe.getEmployes() != null) {
                        for (Employe emp : pe.getEmployes()) {
                            employeCompetenceRepository.findByIdEmploye(emp.getIdEmploye())
                                    .forEach(ec -> competencesEquipe.add(
                                            ec.getCompetence().getNom() + " (niv " + ec.getNiveauMaitrise() + "/5)"
                                    ));
                        }
                    }

                    return Map.<String, Object>of(
                            "titre", pe.getTitre() != null ? pe.getTitre() : "",
                            "domaine", nomDomaine,
                            "description", pe.getDescription() != null ? pe.getDescription() : "",
                            "taille_equipe", pe.getEmployes() != null ? pe.getEmployes().size() : 0,
                            "competences_equipe", competencesEquipe
                    );
                })
                .toList();

        try {
            return objectMapper.writeValueAsString(Map.of(
                    "capacite_ressources_humaines", syntheseParPoste,
                    "domaines_expertise_entreprise", domaines,
                    "projets_realises", projetsRealises
            ));
        } catch (JsonProcessingException e) {
            log.error("Erreur lors de la construction du profil entreprise", e);
            return "{}";
        }
    }


    private MatriceConformiteResponse appelerIaClassique(Long appelOffresId) {
        byte[] pdfBytes = appelOffresService.telechargerDocumentInterne(appelOffresId);

        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        bodyBuilder.part("file", pdfBytes).filename("document.pdf").contentType(MediaType.APPLICATION_PDF);
        bodyBuilder.part("appel_offres_id", appelOffresId);
        bodyBuilder.part("profil_entreprise", construireProfilEntreprise());

        return iaWebClient.post()
                .uri("/matrice-conformite")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .bodyValue(bodyBuilder.build())
                .retrieve()
                .bodyToMono(MatriceConformiteResponse.class)
                .block();
    }

    private MatriceConformiteResponse appelerIaRag(Long appelOffresId) {
        Map<String, Object> corps = Map.of(
                "appel_offres_id", appelOffresId,
                "exigences", construireExigences(appelOffresId),
                "documents_entreprise", construireDocumentsEntreprise());

        return iaWebClient.post()
                .uri("/matrice-conformite-rag")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(corps)
                .retrieve()
                .bodyToMono(MatriceConformiteResponse.class)
                .block();
    }

    /**
     * Exigences DÉJÀ extraites et stockées en base : le RAG ne ré-extrait pas depuis le PDF.
     * - Les exigences REJETÉES à la revue (faux positifs d'extraction, statut REJ) sont exclues ; ATT et VAL sont gardées.
     * - "niveau" = Niveau.valeur, attendu de 1 (CRITIQUE) à 5 (FAIBLE) comme dans le prompt d'extraction.
     *   VÉRIFIE avec : SELECT id_niveau, valeur FROM niveau;  Si ton échelle est inversée ou hors 1..5,
     *   corrige ici (ex. 6 - valeur) : une valeur hors 1..5 fait échouer la requête en 422 (échec visible),
     *   mais une échelle inversée serait silencieuse.
     */
    private List<Map<String, Object>> construireExigences(Long appelOffresId) {
        return exigenceRepository.findByIdAppelOffres(appelOffresId).stream()
                .filter(x -> x.getStatutValidation() != StatutValidation.REJ)
                .map(this::versExigenceIa)
                .toList();
    }

    private Map<String, Object> versExigenceIa(Exigence x) {
        Integer valeur = x.getNiveau() != null ? x.getNiveau().getValeur() : null;
        return Map.<String, Object>of(
                "libelle", x.getLibelle(),
                "description", x.getDescription() != null ? x.getDescription() : "",
                "niveau", valeur != null ? valeur : 3);   // 3 = MOYENNE si le niveau est absent
    }

    /**
     * Corpus de preuves : un document par employé, par projet réalisé et par domaine.
     * - UN DOCUMENT PAR EMPLOYÉ (et non par poste) : « une même personne cumule 5 ans d'expérience ET la certification X »
     *   reste vérifiable. L'agrégation par poste de construireProfilEntreprise() mélange les compétences de tous
     *   les employés d'un poste et peut produire de faux CONFORME sur les exigences combinées.
     * - Pas de nom d'employé : le texte part vers un LLM externe (OpenRouter).
     * - Reconstruit à chaque génération -> certificats expirés et compteurs toujours à jour ; le service IA ne
     *   ré-embedde que si le contenu a changé (cache par hash).
     */
    private List<Map<String, Object>> construireDocumentsEntreprise() {
        List<Map<String, Object>> docs = new ArrayList<>();

        int n = 1;
        for (Employe e : employeRepository.findAll()) {
            String poste = e.getPoste() != null ? e.getPoste().getIntitule() : "non assigné";
            int experience = e.getAnneesExperience() != null ? e.getAnneesExperience() : 0;
            String competences = employeCompetenceRepository.findByIdEmploye(e.getIdEmploye()).stream()
                    .map(ec -> ec.getCompetence().getNom() + " (niv " + ec.getNiveauMaitrise() + "/5)")
                    .collect(Collectors.joining(", "));
            String certificats = certificatRepository.findByIdEmploye(e.getIdEmploye()).stream()
                    .filter(certificatService::estValide)
                    .map(c -> c.getNom() + " - " + c.getOrganisme())
                    .collect(Collectors.joining(", "));
            docs.add(Map.of(
                    "id", "emp-" + n++,
                    "type", "employe",
                    "texte", "Employé — poste : " + poste + " ; expérience : " + experience + " ans"
                            + " ; compétences : " + (competences.isBlank() ? "aucune" : competences)
                            + " ; certifications valides : " + (certificats.isBlank() ? "aucune" : certificats)));
        }

        n = 1;
        for (ProjetEntreprise pe : projetEntrepriseRepository.findAllWithEmployesAndDomaine()) {
            Set<String> competences = new TreeSet<>();
            if (pe.getEmployes() != null) {
                for (Employe emp : pe.getEmployes()) {
                    employeCompetenceRepository.findByIdEmploye(emp.getIdEmploye())
                            .forEach(ec -> competences.add(ec.getCompetence().getNom()));
                }
            }
            String domaine = pe.getDomaine() != null ? pe.getDomaine().getNom() : "non spécifié";
            docs.add(Map.of(
                    "id", "proj-" + n++,
                    "type", "projet",
                    "texte", "Projet réalisé : " + (pe.getTitre() != null ? pe.getTitre() : "")
                            + " ; domaine : " + domaine
                            + " ; description : " + (pe.getDescription() != null ? pe.getDescription() : "")
                            + " ; équipe : " + (pe.getEmployes() != null ? pe.getEmployes().size() : 0) + " personnes"
                            + " ; compétences : " + String.join(", ", competences)));
        }

        n = 1;
        for (var dom : domaineCompetenceRepository.findAll()) {
            docs.add(Map.of(
                    "id", "dom-" + n++,
                    "type", "domaine",
                    "texte", "Domaine d'expertise : " + dom.getNom()
                            + " ; " + dom.getAnneesExperience() + " ans d'expérience"
                            + " ; projets : " + projetRepository.countByIdDomaine(dom.getIdDomaine())
                            + " ; projets entreprise : " + projetEntrepriseRepository.countByIdDomaine(dom.getIdDomaine())));
        }
        return docs;
    }


    @Transactional
    @CircuitBreaker(name = INSTANCE_NAME, fallbackMethod = "genererMatriceFallback")
    @Retry(name = INSTANCE_NAME, fallbackMethod = "genererMatriceFallback")
    public MatriceConformiteResponse genererMatrice(Long appelOffresId) {
        log.info("[Matrice] Début génération pour AO id={} (mode {})", appelOffresId, ragActive ? "RAG" : "classique");

        MatriceConformiteResponse response = ragActive
                ? appelerIaRag(appelOffresId)
                : appelerIaClassique(appelOffresId);

        if (response == null) {
            throw new ServiceIndisponibleException("Le service IA a retourné une réponse vide pour la matrice");
        }

        AppelOffres ao = appelOffresRepository.findById(appelOffresId)
                .orElseThrow(() -> new com.tenderai.tenderai_backend.exception.RessourceIntrouvableException("AO non trouvé"));

        // 1. Sauvegarde du JSON (pour affichage/édition dans l'appli)
        try {
            String json = objectMapper.writeValueAsString(response);
            ao.setMatriceConformiteJson(json);
        } catch (JsonProcessingException e) {
            log.error("Erreur lors de la sérialisation de la matrice", e);
            throw new RuntimeException("Impossible de sérialiser la matrice en JSON", e);
        }


        appelOffresRepository.save(ao);

        auditService.enregistrer(ao.getTitre(),appelOffresId,"GENERATION_MATRICE",null,null,null);
        log.info("[Matrice] Génération et sauvegarde (JSON + Excel) terminées pour AO id={} : score {}%",
                appelOffresId, response.scoreConformite());
        return response;
    }

    public MatriceConformiteResponse getMatrice(Long appelOffresId) {
        AppelOffres ao = appelOffresRepository.findById(appelOffresId)
                .orElseThrow(() -> new com.tenderai.tenderai_backend.exception.RessourceIntrouvableException("AO non trouvé"));

        if (ao.getMatriceConformiteJson() == null || ao.getMatriceConformiteJson().isBlank()) {
            return null;
        }

        try {
            return objectMapper.readValue(ao.getMatriceConformiteJson(), MatriceConformiteResponse.class);
        } catch (JsonProcessingException e) {
            log.error("Erreur lors de la désérialisation de la matrice JSON pour l'AO " + appelOffresId, e);
            return null;
        }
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

            // Couleur dynamique du bandeau score selon le pourcentage
            // vert si ≥ 75 %, orange si ≥ 50 %, rouge sinon
            XSSFColor scoreBgColor;
            int score = matrice.scoreConformite() != null ? matrice.scoreConformite() : 0;
            if (score >= 75) {
                scoreBgColor = new XSSFColor(new byte[]{(byte) 0x1E, (byte) 0x8B, (byte) 0x4C}, null); // vert foncé
            } else if (score >= 50) {
                scoreBgColor = new XSSFColor(new byte[]{(byte) 0xE6, (byte) 0x7E, (byte) 0x22}, null); // orange
            } else {
                scoreBgColor = new XSSFColor(new byte[]{(byte) 0xC0, (byte) 0x39, (byte) 0x2B}, null); // rouge foncé
            }

            // Style du bandeau "Score de Conformité" en haut du fichier
            XSSFCellStyle scoreStyle = (XSSFCellStyle) workbook.createCellStyle();
            scoreStyle.setFillForegroundColor(scoreBgColor);
            scoreStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            scoreStyle.setAlignment(HorizontalAlignment.CENTER);  // AJOUT : centrage horizontal
            scoreStyle.setVerticalAlignment(VerticalAlignment.CENTER); // AJOUT : centrage vertical
            Font scoreFont = workbook.createFont();
            scoreFont.setBold(true);
            scoreFont.setFontHeightInPoints((short) 16); // MODIFICATION : taille augmentée (14 → 16)
            scoreFont.setColor(IndexedColors.WHITE.getIndex()); // AJOUT : texte blanc sur fond coloré
            scoreStyle.setFont(scoreFont);

            // Fusion des cellules A1→G1 pour que le bandeau occupe toute la largeur
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 6));
            Row scoreRow = sheet.createRow(0);
            scoreRow.setHeightInPoints(36); // AJOUT : hauteur de la ligne bandeau augmentée
            Cell scoreCell = scoreRow.createCell(0);
            scoreCell.setCellValue("Matrice de Conformité — Score : " + score + " %"); // MODIFICATION : libellé enrichi
            scoreCell.setCellStyle(scoreStyle);

            //Ligne vide de séparation entre le bandeau et les en-têtes de colonnes
            sheet.createRow(1);

            //En-tête de colonnes avec fond bleu marine et texte blanc
            XSSFCellStyle headerStyle = (XSSFCellStyle) workbook.createCellStyle();
            XSSFColor headerBg = new XSSFColor(new byte[]{(byte) 0x1A, (byte) 0x35, (byte) 0x5E}, null); // bleu marine
            headerStyle.setFillForegroundColor(headerBg);
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER); // AJOUT : centrage des titres
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex()); // AJOUT : texte blanc
            headerFont.setFontHeightInPoints((short) 11);
            headerStyle.setFont(headerFont);
            //bordures sur les 4 côtés de chaque cellule d'en-tête
            headerStyle.setBorderBottom(BorderStyle.MEDIUM);
            headerStyle.setBorderTop(BorderStyle.MEDIUM);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            String[] columns = {"Exigence", "Niveau", "Conformité", "Preuve", "Commentaire"};
            Row headerRow = sheet.createRow(2);
            headerRow.setHeightInPoints(24); //ligne d'en-tête plus haute pour la lisibilité
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            // Gel des deux premières lignes (bandeau + en-têtes) pour garder
            // les colonnes visibles lors du défilement vertical
            sheet.createFreezePane(0, 3);


            //  • styleBase          : fond blanc / gris alterné (lignes paires)
            //  • styleConformeCell  : cellule "conformite" verte
            //  • styleNonConformeCell : cellule "conformite" rouge
            //  • stylePartielCell   : cellule "conformite" orange

            // Style de cellule de données de base (texte normal, bordures fines, retour à la ligne)
            CellStyle styleBase = workbook.createCellStyle();
            styleBase.setBorderBottom(BorderStyle.THIN);
            styleBase.setBorderTop(BorderStyle.THIN);
            styleBase.setBorderLeft(BorderStyle.THIN);
            styleBase.setBorderRight(BorderStyle.THIN);
            styleBase.setWrapText(true);
            styleBase.setVerticalAlignment(VerticalAlignment.TOP); //alignement haut pour le texte long

            //Style de ligne alternée (fond gris très clair pour les lignes paires)
            XSSFCellStyle styleAlt = (XSSFCellStyle) workbook.createCellStyle();
            styleAlt.cloneStyleFrom(styleBase);
            XSSFColor altBg = new XSSFColor(new byte[]{(byte) 0xF2, (byte) 0xF4, (byte) 0xF8}, null); // gris-bleu très clair
            styleAlt.setFillForegroundColor(altBg);
            styleAlt.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            //Style cellule conformité CONFORME → fond vert pastel, texte vert foncé, gras
            XSSFCellStyle styleConforme = (XSSFCellStyle) workbook.createCellStyle();
            styleConforme.cloneStyleFrom(styleBase);
            styleConforme.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 0xD4, (byte) 0xED, (byte) 0xDA}, null));
            styleConforme.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            styleConforme.setAlignment(HorizontalAlignment.CENTER);
            Font fontConforme = workbook.createFont();
            fontConforme.setBold(true);
            fontConforme.setColor(new XSSFColor(new byte[]{(byte) 0x15, (byte) 0x5724}, null).getIndex());
            styleConforme.setFont(fontConforme);

            //Style cellule conformité NON_CONFORME → fond rouge pastel, texte rouge foncé, gras
            XSSFCellStyle styleNonConforme = (XSSFCellStyle) workbook.createCellStyle();
            styleNonConforme.cloneStyleFrom(styleBase);
            styleNonConforme.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 0xF8, (byte) 0xD7, (byte) 0xDA}, null));
            styleNonConforme.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            styleNonConforme.setAlignment(HorizontalAlignment.CENTER);
            Font fontNonConforme = workbook.createFont();
            fontNonConforme.setBold(true);
            fontNonConforme.setColor(new XSSFColor(new byte[]{(byte) 0x84, (byte) 0x18, (byte) 0x20}, null).getIndex());
            styleNonConforme.setFont(fontNonConforme);

            //Style cellule conformité PARTIEL → fond orange pastel, texte orange foncé, gras
            XSSFCellStyle stylePartiel = (XSSFCellStyle) workbook.createCellStyle();
            stylePartiel.cloneStyleFrom(styleBase);
            stylePartiel.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 0xFF, (byte) 0xE6, (byte) 0xBA}, null));
            stylePartiel.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            stylePartiel.setAlignment(HorizontalAlignment.CENTER);
            Font fontPartiel = workbook.createFont();
            fontPartiel.setBold(true);
            fontPartiel.setColor(new XSSFColor(new byte[]{(byte) 0x85, (byte) 0x45, (byte) 0x00}, null).getIndex());
            stylePartiel.setFont(fontPartiel);

            //Remplissage des lignes de données avec alternance
            // de couleurs de fond et coloration de la cellule "Conformité"
            int rowIdx = 3;
            for (LigneMatriceDto ligne : matrice.lignes()) {
                Row row = sheet.createRow(rowIdx);
                row.setHeightInPoints(40); // AJOUT : hauteur de ligne augmentée pour le texte long

                //alternance de fond (ligne paire = gris clair, ligne impaire = blanc)
                boolean estLignePaire = (rowIdx % 2 == 0);
                CellStyle styleRangee = estLignePaire ? styleAlt : styleBase;

                // Cellules textuelles avec le style de rangée (alternance)
                Cell c0 = row.createCell(0); c0.setCellValue(ligne.exigence());      c0.setCellStyle(styleRangee);
                Cell c1 = row.createCell(1); c1.setCellValue(ligne.niveau());          c1.setCellStyle(styleRangee);

                //Colonne "Conformité" (index 2) colorée selon la valeur
                Cell c2 = row.createCell(2);
                c2.setCellValue(ligne.conformite());
                String val = ligne.conformite() != null ? ligne.conformite().toUpperCase() : "";
                if (val.contains("NON")) {
                    c2.setCellStyle(styleNonConforme); // rouge pastel
                } else if (val.contains("PARTIEL")) {
                    c2.setCellStyle(stylePartiel);     // orange pastel
                } else if (val.contains("CONFORME")) {
                    c2.setCellStyle(styleConforme);    // vert pastel
                } else {
                    c2.setCellStyle(styleRangee);      // style par défaut si valeur inconnue
                }

                Cell c3 = row.createCell(3); c3.setCellValue(ligne.preuve());   c3.setCellStyle(styleRangee);
                Cell c4 = row.createCell(4); c4.setCellValue(ligne.commentaire());  c4.setCellStyle(styleRangee);

                rowIdx++;
            }

            //Largeurs de colonnes personnalisées au lieu de
            // l'auto-size seul, pour éviter les colonnes trop étroites ou
            // trop larges sur les textes longs (justification, action requise)
            // Largeurs en unités POI (1 unité ≈ 1/256 de caractère)
            int[] largeurs = {
                    12000,  // Exigence
                    4000,   // Niveau
                    5000,   // Conformité
                    14000,  // Preuve
                    14000   // Commentaire
            };
            for (int i = 0; i < largeurs.length; i++) {
                sheet.setColumnWidth(i, largeurs[i]);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("Erreur lors de la génération de l'Excel de matrice", e);
            throw new RuntimeException("Impossible de générer le fichier Excel", e);
        }
    }

    /**
     * Retourne un nom de fichier sûr, basé sur le titre de l'AO, pour le téléchargement
     * de la matrice Excel. Si le titre contient des caractères non autorisés dans un nom de fichier,
     * ils sont remplacés par des underscores.
     */
    public String genererNomFichierExcel(Long idAppelOffres) {
        AppelOffres ao=appelOffresService.getOuLeve(idAppelOffres);
        String titre = ao.getTitre();
        String titreNettoye = (titre == null || titre.isBlank()) /*si le titre est vide ou contient
        que des espace on ecrit l'id de l'AO*/
                ? "AO-" + idAppelOffres
                : titre.trim()
                .replaceAll("[^a-zA-Z0-9À-ÿ\\s-]", "")   // retire les caractères interdits/spéciaux
                .replaceAll("\\s+", "_");                 // remplace les espaces par des underscores

        return "matrice-conformite-" + titreNettoye + ".xlsx";
    }

    public byte[] getMatriceExcel(Long idAppelOffres) {
        MatriceConformiteResponse matrice = getMatrice(idAppelOffres);   // 1. id → objet matrice (via le JSON en base)
        if (matrice == null) {
            return null;
        }
        return exporterMatriceExcel(matrice);   // 2. objet matrice → bytes Excel (réutilise ta méthode existante)
    }
}