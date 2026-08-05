package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.JalonCreationRequest;
import com.tenderai.tenderai_backend.dto.JalonResponse;
import com.tenderai.tenderai_backend.dto.JalonUpdateRequest;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import com.tenderai.tenderai_backend.entities.Jalon;
import com.tenderai.tenderai_backend.enums.OrigineDonnee;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.exception.TransitionInvalideException;
import com.tenderai.tenderai_backend.mappers.JalonMapper;
import com.tenderai.tenderai_backend.repositories.AppelOffresRepository;
import com.tenderai.tenderai_backend.repositories.JalonRepository;
import com.tenderai.tenderai_backend.services.common.KeycloakUtils;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class JalonService {

    private final JalonRepository jalonRepository;
    private final AppelOffresRepository appelOffresRepository;
    private final JalonMapper jalonMapper;
    private final AppelOffresService appelOffresService;

    public JalonService(JalonRepository jalonRepository, AppelOffresRepository appelOffresRepository,
                        JalonMapper jalonMapper, AppelOffresService appelOffresService) {
        this.jalonRepository = jalonRepository;
        this.appelOffresRepository = appelOffresRepository;
        this.jalonMapper = jalonMapper;
        this.appelOffresService = appelOffresService;
    }

    /**
     * A appeler par le pipeline d'extraction IA.
     * origine = EXTRACTION_IA -> statutValidation initial = ATT.
     */
    public Jalon creerDepuisExtraction(Long idAppelOffres, String libelle, LocalDate datePrevue, int pageSource) {
        AppelOffres appelOffres = getAppelOffresOuLeve(idAppelOffres);

        Jalon jalon = construireJalon(appelOffres, libelle, datePrevue, pageSource,
                OrigineDonnee.EXTRACTION_IA, StatutValidation.ATT);

        return jalonRepository.save(jalon);
    }

    /**
     * Saisie manuelle par un utilisateur (ex. echeance interne non presente dans le cahier des charges).
     * origine = SAISIE_MANUELLE -> statutValidation initial = VAL directement.
     */
    public JalonResponse creerManuellement(Long idAppelOffres, JalonCreationRequest requete, Authentication auth) {
        AppelOffres appelOffres = getAppelOffresOuLeve(idAppelOffres);
        appelOffresService.verifierProprietaire(appelOffres, auth);

        Jalon jalon = jalonMapper.toEntity(requete);
        jalon.setIdAppelOffres(appelOffres.getIdAppelOffres());
        jalon.setAppelOffres(appelOffres);
        jalon.setOrigine(OrigineDonnee.SAISIE_MANUELLE);
        jalon.setStatutValidation(StatutValidation.VAL);

        Jalon sauvegarde = jalonRepository.save(jalon);
        return jalonMapper.toResponse(sauvegarde);
    }

    // Extrait de creerDepuisExtraction() et creerManuellement() pour eviter de dupliquer
    // le builder : les deux methodes ne different que par les valeurs qu'elles passent
    // (origine, statutValidation, pageSource), pas par la structure de construction.
    public Jalon construireJalon(AppelOffres appelOffres, String libelle, LocalDate datePrevue, Integer pageSource,
                                 OrigineDonnee origine, StatutValidation statutValidation) {
        return Jalon.builder()
                .appelOffres(appelOffres)
                .idAppelOffres(appelOffres.getIdAppelOffres())
                .libelle(libelle)
                .datePrevue(datePrevue)
                .pageSource(pageSource)
                .origine(origine)
                .statutValidation(statutValidation)
                .build();
    }

    public JalonResponse valider(Long idJalon, Authentication auth) {
        Jalon jalon = getJalonOuLeve(idJalon);
        appelOffresService.verifierProprietaire(jalon.getAppelOffres(), auth);
        exigerStatut(jalon, StatutValidation.ATT, "valider");
        jalon.setStatutValidation(StatutValidation.VAL);
        Jalon sauvegarde=jalonRepository.save(jalon);
        return jalonMapper.toResponse(sauvegarde);
    }

    public JalonResponse rejeter(Long idJalon, Authentication auth) {
        Jalon jalon = getJalonOuLeve(idJalon);
        appelOffresService.verifierProprietaire(jalon.getAppelOffres(), auth);
        exigerStatut(jalon, StatutValidation.ATT, "rejeter");
        jalon.setStatutValidation(StatutValidation.REJ);
        Jalon sauvegarde=jalonRepository.save(jalon);
        return jalonMapper.toResponse(sauvegarde);    }

    /**
     * Ne touche jamais statutValidation, memes principe que ExigenceService.modifier().
     */
    public JalonResponse modifier(Long idJalon, JalonUpdateRequest requete, Authentication auth) {
        Jalon jalon = getJalonOuLeve(idJalon);
        appelOffresService.verifierProprietaire(jalon.getAppelOffres(), auth);
        jalon.setLibelle(requete.libelle());
        jalon.setDatePrevue(requete.datePrevue());
        Jalon sauvegarde=jalonRepository.save(jalon);
        return jalonMapper.toResponse(sauvegarde);    }

    @Transactional(readOnly = true)
    public List<JalonResponse> listerParAppelOffres(Long idAppelOffres) {
        return jalonRepository.findByAppelOffresIdAppelOffres(idAppelOffres)
                .stream().map(jalonMapper::toResponse).toList();
    }

    private void exigerStatut(Jalon jalon, StatutValidation attendu, String action) {
        if (jalon.getStatutValidation() != attendu) {
            throw new TransitionInvalideException(
                    "Impossible de " + action + " un jalon dont le statut est deja "
                            + jalon.getStatutValidation());
        }
    }

    private AppelOffres getAppelOffresOuLeve(Long id) {
        return appelOffresRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("AppelOffres introuvable : " + id));
    }

    private Jalon getJalonOuLeve(Long id) {
        return jalonRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Jalon introuvable : " + id));
    }


}