package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.ExigenceCreationRequest;
import com.tenderai.tenderai_backend.dto.ExigenceResponse;
import com.tenderai.tenderai_backend.dto.ExigenceUpdateRequest;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.entities.Exigence;
import com.tenderai.tenderai_backend.entities.Lot;
import com.tenderai.tenderai_backend.entities.Niveau;
import com.tenderai.tenderai_backend.entities.TypeExigence;
import com.tenderai.tenderai_backend.enums.OrigineDonnee;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.exception.TransitionInvalideException;
import com.tenderai.tenderai_backend.mappers.ExigenceMapper;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import com.tenderai.tenderai_backend.repositories.ExigenceRepository;
import com.tenderai.tenderai_backend.repositories.LotRepository;
import com.tenderai.tenderai_backend.repositories.NiveauRepository;
import com.tenderai.tenderai_backend.repositories.TypeExigenceRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ExigenceService {

    private static final String NOM_ENTITE = "Exigence";

    private final ExigenceRepository exigenceRepository;
    private final AppelOffresRepository appelOffresRepository;
    private final LotRepository lotRepository;
    private final TypeExigenceRepository typeExigenceRepository;
    private final NiveauRepository niveauRepository;
    private final AuditService auditService;
    private final ExigenceMapper exigenceMapper;
    private final AppelOffresService appelOffresService;

    public ExigenceService(ExigenceRepository exigenceRepository,
                           AppelOffresRepository appelOffresRepository,
                           LotRepository lotRepository,
                           TypeExigenceRepository typeExigenceRepository,
                           NiveauRepository niveauRepository,
                           AuditService auditService,
                           ExigenceMapper exigenceMapper,
                           AppelOffresService appelOffresService) {
        this.exigenceRepository = exigenceRepository;
        this.appelOffresRepository = appelOffresRepository;
        this.lotRepository = lotRepository;
        this.typeExigenceRepository = typeExigenceRepository;
        this.niveauRepository = niveauRepository;
        this.auditService = auditService;
        this.exigenceMapper=exigenceMapper;
        this.appelOffresService = appelOffresService;
    }

    /**
     * A appeler par le pipeline d'extraction IA (pas par un endpoint utilisateur final).
     * origine = EXTRACTION_IA -> statutValidation initial = ATT
     */
    public Exigence creerDepuisExtraction(Long idAppelOffres, Long idTypeExigence, String libelle,
                                          String description, Long idNiveau, int pageSource, Long idLot) {
        AppelOffres appelOffres = getAppelOffresOuLeve(idAppelOffres);
        TypeExigence type = getTypeExigenceOuLeve(idTypeExigence);
        Niveau niveau = getNiveauOuLeve(idNiveau);
        Lot lot = idLot != null ? lotRepository.findById(idLot).orElse(null) : null;

        Exigence exigence = construireExigence(appelOffres, lot, type, libelle, description, niveau,
                pageSource, OrigineDonnee.EXTRACTION_IA, StatutValidation.ATT);

        Exigence sauvegardee = exigenceRepository.save(exigence);
        auditService.enregistrer(NOM_ENTITE, sauvegardee.getIdExigence(), "CREATE",
                null, null, "Extraction IA : " + libelle);
        return sauvegardee;
    }

    /**
     * Saisie manuelle par un utilisateur via l'UI.
     * origine = SAISIE_MANUELLE -> statutValidation initial = VAL directement
     * (deja fiable par construction, pas besoin de revue).
     */
    public ExigenceResponse creerManuellement(Long idAppelOffres, ExigenceCreationRequest requete, Authentication auth) {
        AppelOffres appelOffres = getAppelOffresOuLeve(idAppelOffres);
        appelOffresService.verifierProprietaire(appelOffres, auth);
        TypeExigence type = getTypeExigenceOuLeve(requete.idTypeExigence());
        Niveau niveau = getNiveauOuLeve(requete.idNiveau());

        Lot lot = null;
        if (requete.idLot() != null) {
            lot = lotRepository.findById(requete.idLot())
                    .orElseThrow(() -> new RessourceIntrouvableException("Lot introuvable : " + requete.idLot()));
        }

        Exigence exigence = construireExigence(appelOffres, lot, type, requete.libelle(), requete.description(),
                niveau, 0, OrigineDonnee.SAISIE_MANUELLE, StatutValidation.VAL);

        Exigence sauvegardee = exigenceRepository.save(exigence);
        auditService.enregistrer(NOM_ENTITE, sauvegardee.getIdExigence(), "CREATE",
                null, null, "Saisie manuelle : " + requete.libelle());
        return exigenceMapper.toResponse(sauvegardee);
    }

    // Extrait de creerDepuisExtraction() et creerManuellement() pour eviter de dupliquer
    // le builder : les deux methodes ne different que par les valeurs qu'elles passent
    // (origine, statutValidation, lot), pas par la structure de construction.
    public Exigence construireExigence(AppelOffres appelOffres, Lot lot, TypeExigence type, String libelle,
                                       String description, Niveau niveau, Integer pageSource,
                                       OrigineDonnee origine, StatutValidation statutValidation) {
        return Exigence.builder()
                .appelOffres(appelOffres)
                .idAppelOffres(appelOffres.getIdAppelOffres())
                .lot(lot)
                .idLot(lot != null ? lot.getIdLot() : null)
                .type(type)
                .idTypeExigence(type.getIdTypeExigence())
                .libelle(libelle)
                .description(description)
                .niveau(niveau)
                .idNiveau(niveau.getIdNiveau())
                .pageSource(pageSource)
                .origine(origine)
                .statutValidation(statutValidation)
                .build();
    }

    /**
     * Transition ATT -> VAL uniquement. Voir exigerStatut().
     */
    public ExigenceResponse valider(Long idExigence, Authentication auth) {
        Exigence exigence = getExigenceOuLeve(idExigence);
        appelOffresService.verifierProprietaire(exigence.getAppelOffres(), auth);
        exigerStatut(exigence, StatutValidation.ATT, "valider");
        StatutValidation ancien = exigence.getStatutValidation();
        exigence.setStatutValidation(StatutValidation.VAL);
        Exigence sauvegardee = exigenceRepository.save(exigence);
        auditService.enregistrer(NOM_ENTITE, idExigence, "VALIDATION",
                "statutValidation", ancien.name(), StatutValidation.VAL.name());
        return exigenceMapper.toResponse(sauvegardee);
    }

    /**
     * Transition ATT -> REJ uniquement. Pour un faux positif d'extraction
     * (ligne qui n'aurait jamais du etre creee), pas pour une valeur simplement inexacte
     * (dans ce cas, modifier() est le bon outil).
     */
    public ExigenceResponse rejeter(Long idExigence, Authentication auth) {
        Exigence exigence = getExigenceOuLeve(idExigence);
        appelOffresService.verifierProprietaire(exigence.getAppelOffres(), auth);
        exigerStatut(exigence, StatutValidation.ATT, "rejeter");
        StatutValidation ancien = exigence.getStatutValidation();
        exigence.setStatutValidation(StatutValidation.REJ);
        Exigence sauvegardee = exigenceRepository.save(exigence);
        auditService.enregistrer(NOM_ENTITE, idExigence, "REJET",
                "statutValidation", ancien.name(), StatutValidation.REJ.name());
        return exigenceMapper.toResponse(sauvegardee);
    }

    /**
     * Corrige le contenu (valeur fausse mais exigence reelle).
     * Ne touche JAMAIS statutValidation : seules valider()/rejeter() font transiter le statut,
     * pour eviter qu'une simple edition fasse basculer silencieusement un statut REJ vers VAL.
     */
    public ExigenceResponse modifier(Long idExigence, ExigenceUpdateRequest requete, Authentication auth) {
        Exigence exigence = getExigenceOuLeve(idExigence);
        appelOffresService.verifierProprietaire(exigence.getAppelOffres(), auth);
        Niveau nouveauNiveau = getNiveauOuLeve(requete.idNiveau());

        String ancienLibelle = exigence.getLibelle();
        Integer ancienNiveau = exigence.getNiveau() != null ? exigence.getNiveau().getValeur() : null;

        exigence.setLibelle(requete.libelle());
        exigence.setDescription(requete.description());
        exigence.setIdNiveau(nouveauNiveau.getIdNiveau());
        Exigence sauvegardee = exigenceRepository.save(exigence);

        if (!ancienLibelle.equals(requete.libelle())) {
            auditService.enregistrer(NOM_ENTITE, idExigence, "UPDATE", "libelle", ancienLibelle, requete.libelle());
        }
        if (ancienNiveau == null || !ancienNiveau.equals(nouveauNiveau.getValeur())) {
            auditService.enregistrer(NOM_ENTITE, idExigence, "UPDATE", "niveau",
                    String.valueOf(ancienNiveau), String.valueOf(nouveauNiveau.getValeur()));
        }

        return exigenceMapper.toResponse(sauvegardee);
    }

    @Transactional(readOnly = true)
    public List<ExigenceResponse> listerParAppelOffres(Long idAppelOffres) {
        return exigenceRepository.findByIdAppelOffres(idAppelOffres)
                .stream().map(exigenceMapper::toResponse).toList();
    }

    private void exigerStatut(Exigence exigence, StatutValidation attendu, String action) {
        if (exigence.getStatutValidation() != attendu) {
            throw new TransitionInvalideException(
                    "Impossible de " + action + " une exigence dont le statut est deja "
                            + exigence.getStatutValidation());
        }
    }

    private AppelOffres getAppelOffresOuLeve(Long id) {
        return appelOffresRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : " + id));
    }

    private Exigence getExigenceOuLeve(Long id) {
        return exigenceRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Exigence introuvable : " + id));
    }

    private TypeExigence getTypeExigenceOuLeve(Long id) {
        return typeExigenceRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("TypeExigence introuvable : " + id));
    }

    private Niveau getNiveauOuLeve(Long id) {
        return niveauRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Niveau introuvable : " + id));
    }



}