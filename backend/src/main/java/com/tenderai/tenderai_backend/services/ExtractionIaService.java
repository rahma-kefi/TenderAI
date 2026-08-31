package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.ExigenceExtraiteDto;
import com.tenderai.tenderai_backend.dto.ExtractionIaResponse;
import com.tenderai.tenderai_backend.dto.JalonExtraitDto;
import com.tenderai.tenderai_backend.dto.LotsExtraitDto;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.entities.Niveau;
import com.tenderai.tenderai_backend.entities.TypeExigence;
import com.tenderai.tenderai_backend.enums.StatutTraitement;
import com.tenderai.tenderai_backend.exception.ServiceIndisponibleException;
import com.tenderai.tenderai_backend.repositories.NiveauRepository;
import com.tenderai.tenderai_backend.repositories.TypeExigenceRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;

/**
 * Service responsable du déclenchement et de la persistance de l'extraction IA.
 *
 * Flux :
 *   1. Passage statut AO → ENC (Analyse en cours)
 *   2. Appel POST /extract/{id} sur le Service IA via le Gateway
 *   3. Persistance des Exigences et Jalons extraits
 *   4. Passage statut AO → ANA (Analysé)
 *
 * Résilience :
 *   - @Retry       : réessaie jusqu'à 3 fois sur erreur réseau transitoire
 *   - @CircuitBreaker : coupe le circuit après trop d'échecs consécutifs
 *   - fallback     : restaure le statut TEL et retourne une erreur 503 claire
 */
@Service
public class ExtractionIaService {

    private static final Logger log = LoggerFactory.getLogger(ExtractionIaService.class);
    private static final String INSTANCE_NAME = "fastapiExtraction";

    private final WebClient iaWebClient;
    private final ExigenceService exigenceService;
    private final JalonService jalonService;
    private final AppelOffresService appelOffresService;
    private final TypeExigenceRepository typeExigenceRepository;
    private final NiveauRepository niveauRepository;
    private final LotService lotService;
    private final AuditService auditService;

    public ExtractionIaService(WebClient iaWebClient,
                               ExigenceService exigenceService,
                               JalonService jalonService,
                               AppelOffresService appelOffresService,
                               TypeExigenceRepository typeExigenceRepository,
                               NiveauRepository niveauRepository, LotService lotService, AuditService auditService) {
        this.iaWebClient = iaWebClient;
        this.exigenceService = exigenceService;
        this.jalonService = jalonService;
        this.appelOffresService = appelOffresService;
        this.typeExigenceRepository = typeExigenceRepository;
        this.niveauRepository = niveauRepository;
        this.lotService = lotService;
        this.auditService = auditService;
    }

    /**
     * Déclenche l'extraction IA pour un Appel d'Offres donné et persiste les résultats.
     *
     * @param appelOffresId l'identifiant de l'AO à analyser
     * @return un Map contenant le nombre d'exigences et jalons créés
     */
    @CircuitBreaker(name = INSTANCE_NAME, fallbackMethod = "extraireEtPersisterFallback")
    @Retry(name = INSTANCE_NAME, fallbackMethod = "extraireEtPersisterFallback")
    @Transactional
    public Map<String, Integer> extraireEtPersister(Long appelOffresId) {
        // 1. Passage en statut ENC (Analyse en cours)
        appelOffresService.changerStatut(appelOffresId, StatutTraitement.ENC, null);
        log.info("[IA] Début extraction pour AO id={}", appelOffresId);

        // 2. Récupération du document directement depuis la base (appel interne, sans vérification de propriétaire)
        AppelOffres ao = appelOffresService.getOuLeve(appelOffresId);
        byte[] pdfBytes = appelOffresService.telechargerDocumentInterne(appelOffresId);
        String contentType = ao.getContentType() != null ? ao.getContentType() : "application/pdf";
        String nomFichier = ao.getNomFichierOriginal() != null ? ao.getNomFichierOriginal() : "document";

        // 3. Envoi du document au Service IA en multipart (le service IA n'a plus besoin de rappeler le backend)
        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        bodyBuilder.part("file", pdfBytes).filename(nomFichier).contentType(org.springframework.http.MediaType.parseMediaType(contentType));
        bodyBuilder.part("appel_offres_id", appelOffresId);

        ExtractionIaResponse response = iaWebClient.post()
                .uri("/extract")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .bodyValue(bodyBuilder.build())
                .retrieve()
                .bodyToMono(ExtractionIaResponse.class)
                .block();

        if (response == null) {
            throw new ServiceIndisponibleException("Le service IA a retourné une réponse vide");
        }

        // 3. Persistance des lots extraits (EN PREMIER)
        int lotCrees = 0;
        java.util.Map<String, Long> numeroLotToId = new java.util.HashMap<>();
        if (response.lotsExtraits() != null) {
            for (LotsExtraitDto dto : response.lotsExtraits()) {
                com.tenderai.tenderai_backend.entities.Lot lot = lotService.creerDepuisExtraction(
                        appelOffresId, dto.intitule(), dto.numero(), dto.pageDebut(), dto.pageFin()
                );
                numeroLotToId.put(dto.numero(), lot.getIdLot());
                lotCrees++;
            }
        }

        // 4. Persistance des exigences extraites
        int exigencesCreees = 0;
        if (response.exigencesExtraites() != null) {
            for (ExigenceExtraiteDto dto : response.exigencesExtraites()) {
                // Résolution du type par code (PROFIL, TECHNOLOGIE, CONFORMITE)
                TypeExigence type = typeExigenceRepository.findByCode(dto.type())
                        .orElseGet(() -> typeExigenceRepository.findByCode("CONFORMITE")
                                .orElseThrow(() -> new ServiceIndisponibleException(
                                        "Type d'exigence 'CONFORMITE' introuvable en base")));
                // Résolution du niveau par valeur (1-5), fallback sur 3 (Moyenne)
                Niveau niveau = niveauRepository.findByValeur(dto.niveau())
                        .orElseGet(() -> niveauRepository.findByValeur(3)
                                .orElseThrow(() -> new ServiceIndisponibleException(
                                        "Niveau 3 introuvable en base")));

                Long idLot = dto.numeroLot() != null ? numeroLotToId.get(dto.numeroLot()) : null;

                exigenceService.creerDepuisExtraction(
                        appelOffresId,
                        type.getIdTypeExigence(),
                        dto.libelle(),
                        dto.description(),
                        niveau.getIdNiveau(),
                        dto.pageSource(),
                        idLot
                );
                exigencesCreees++;
            }
        }

        // 5. Persistance des jalons extraits
        int jalonsCreees = 0;
        if (response.jalonsExtraits() != null) {
            for (JalonExtraitDto dto : response.jalonsExtraits()) {
                jalonService.creerDepuisExtraction(
                        appelOffresId,
                        dto.libelle(),
                        dto.datePrevue(),
                        dto.pageSource()
                );
                jalonsCreees++;
            }
        }

        // 6. Passage en statut ANA (Analysé)
        appelOffresService.changerStatut(appelOffresId, StatutTraitement.ANA, null);
        ao = appelOffresService.getOuLeve(appelOffresId);
        auditService.enregistrer(ao.getTitre(),appelOffresId,"EXTRACTION_IA",null,null,null);
        log.info("[IA] Extraction terminée pour AO id={} : {} exigences, {} jalons créés",
                appelOffresId, exigencesCreees, jalonsCreees);

        return Map.of("exigencesCreees", exigencesCreees, "jalonsCreees", jalonsCreees);
    }

    /**
     * Méthode de fallback Resilience4j — appelée automatiquement si :
     * - Le circuit est OPEN (trop d'échecs consécutifs)
     * - Tous les réessais (@Retry) ont échoué
     *
     * Restaure le statut de l'AO à TEL pour permettre une nouvelle tentative manuelle.
     */
    public Map<String, Integer> extraireEtPersisterFallback(Long appelOffresId, Throwable cause) {
        log.error("[IA] Fallback activé pour AO id={} — cause : {}", appelOffresId, cause.getMessage());

        // Restauration du statut pour permettre une nouvelle tentative
        try {
            appelOffresService.changerStatut(appelOffresId, StatutTraitement.TEL, null);
            log.info("[IA] Statut AO id={} restauré à TEL", appelOffresId);
        } catch (Exception e) {
            log.error("[IA] Impossible de restaurer le statut de l'AO id={} : {}", appelOffresId, e.getMessage());
        }

        // Remontée d'une erreur HTTP 4xx du service IA (ex: PDF non trouvé)
        if (cause instanceof WebClientResponseException wcre) {
            log.error("[IA] Détail de l'erreur du service IA : {}", wcre.getResponseBodyAsString());
            throw new ServiceIndisponibleException(
                    "Le service IA a retourné une erreur HTTP " + wcre.getStatusCode() +
                            " pour l'AO " + appelOffresId + ". Vérifiez que le document existe.");
        }

        Throwable rootCause = cause.getCause() != null ? cause.getCause() : cause;
        String causeMsg = rootCause.getMessage();
        if (causeMsg == null) {
            causeMsg = "Exception " + rootCause.getClass().getSimpleName() + " sans message";
        }

        throw new ServiceIndisponibleException(
                "Le service d'extraction IA est indisponible pour l'AO " + appelOffresId +
                        ". (Cause: " + causeMsg + ")");
    }
}
