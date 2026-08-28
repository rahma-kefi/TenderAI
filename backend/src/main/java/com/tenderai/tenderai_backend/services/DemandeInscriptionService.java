package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.DemandeInscriptionRequest;
import com.tenderai.tenderai_backend.dto.DemandeInscriptionResponse;
import com.tenderai.tenderai_backend.entities.DemandeInscription;
import com.tenderai.tenderai_backend.enums.StatutValidation;
import com.tenderai.tenderai_backend.exception.DemandeInscriptionDejaExistanteException;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.exception.TransitionInvalideException;
import com.tenderai.tenderai_backend.mappers.DemandeInscriptionMapper;
import com.tenderai.tenderai_backend.repositories.DemandeInscriptionRepository;
import com.tenderai.tenderai_backend.services.common.KeycloakUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.http.HttpHeaders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;


@Service
public class DemandeInscriptionService {

    private final DemandeInscriptionRepository demandeInscriptionRepository;
    private final RestClient authServiceRestClient;
    private final AuditService auditService;
    private final DemandeInscriptionMapper mapper;
    private final DemandeInscriptionMapper demandeInscriptionMapper;
    private final KeycloakUtils keycloakUtils;

    private static final List<StatutValidation> statutActifs=List.of(StatutValidation.ATT,StatutValidation.VAL);

    public DemandeInscriptionService(DemandeInscriptionRepository demandeInscriptionRepository, AuditService auditService, RestClient authServiceRestClient,
    DemandeInscriptionMapper demandeInscriptionMapper, KeycloakUtils keycloakUtils){
        this.demandeInscriptionRepository=demandeInscriptionRepository;
        this.authServiceRestClient=authServiceRestClient;
        this.auditService=auditService;
        this.demandeInscriptionMapper = demandeInscriptionMapper;
        this.mapper=demandeInscriptionMapper;
        this.keycloakUtils = keycloakUtils;
    }

    public DemandeInscriptionResponse soumettre(DemandeInscriptionRequest request){
        Optional<DemandeInscription> demandeEmailExiste=demandeInscriptionRepository.findDemandeInscriptionsByEmailAndStatutValidationIn(request.email(),statutActifs);
        Optional<DemandeInscription> demandeUsernameExiste = demandeInscriptionRepository.findDemandeInscriptionsByUsernameAndStatutValidationIn(request.username(), statutActifs);
        if(demandeEmailExiste.isPresent() || demandeUsernameExiste.isPresent()){
            throw new DemandeInscriptionDejaExistanteException("Impossible de traiter cette demande. Vérifier vos données ou contacter le support");
        }
        DemandeInscription demande =mapper.toEntity(request);
        demande.setStatutValidation(StatutValidation.ATT);
        demande.setDateCreation(LocalDateTime.now());

        DemandeInscription enregistree = demandeInscriptionRepository.save(demande);

        auditService.enregistrerAvecUtilisateur("DemandeInscription", enregistree.getIdDemande(), "DEMANDE_INSCRIPTION",
                null, null, "ATT", request.username());

        return demandeInscriptionMapper.toResponse(enregistree);    }

    @Transactional(readOnly = true)
    public List<DemandeInscriptionResponse> listerTout(){
        return demandeInscriptionRepository.findAll()
                .stream().map(demandeInscriptionMapper::toResponse)
                .toList();
    }

    private void exigerStatut(DemandeInscription demande, StatutValidation attendu, String action){
        if(demande.getStatutValidation()!=attendu){
            throw new TransitionInvalideException("impossible de "+action+" un compte dont le statut est déjà"
            +demande.getStatutValidation());
        }
    }


    @Transactional
    public DemandeInscriptionResponse approuver(Long idDemande, Authentication auth){
        DemandeInscription demande = getOuLeveDemande(idDemande);
        exigerStatut(demande,StatutValidation.ATT,"Valider");

        String tokenValue = ((JwtAuthenticationToken) auth).getToken().getTokenValue();

        try {
            authServiceRestClient.post()
                    .uri("/internal/utilisateurs/")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenValue)
                    .body(new CreationUtilisateurRequest(
                            demande.getUsername(), demande.getEmail(),
                            demande.getNom(), demande.getPrenom(), demande.getRole().name()
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            // L'auth-service a répondu avec une erreur HTTP (409 user déjà existant,
            // 404 rôle introuvable, 500 erreur Keycloak...)
            // On extrait le message du corps de la réponse si possible.
            String detail = ex.getResponseBodyAsString();
            if (detail == null || detail.isBlank()) {
                detail = "Erreur lors de la création du compte (HTTP " + ex.getStatusCode().value() + ")";
            }
            throw new IllegalStateException(detail);
        } catch (Exception ex) {
            // Erreur réseau (auth-service injoignable, timeout...)
            throw new IllegalStateException("L'auth-service est injoignable. Vérifiez qu'il est bien démarré.");
        }

        demande.setStatutValidation(StatutValidation.VAL);
        demande.setDateTraitement(LocalDateTime.now());
        demande.setTraitePar(keycloakUtils.idKeycloak(auth));
        DemandeInscription sauvegardee= demandeInscriptionRepository.save(demande);
        
        auditService.enregistrer("DemandeInscription", sauvegardee.getIdDemande(), "APPROBATION_INSCRIPTION",
                null, null, "VAL");
                
        return demandeInscriptionMapper.toResponse(sauvegardee);

    }

    private DemandeInscription getOuLeveDemande(Long idDemande) {
        return demandeInscriptionRepository.findDemandeInscriptionsByIdDemande(idDemande)
                .orElseThrow(()->new RessourceIntrouvableException("Demande avec l'Id: "+idDemande+" introuvable"));
    }

    @Transactional
    public DemandeInscriptionResponse rejeter(Long idDemande, String rejet, Authentication auth){
        DemandeInscription demande =getOuLeveDemande(idDemande);
        exigerStatut(demande,StatutValidation.ATT,"Rejeter");

        String tokenValue = ((JwtAuthenticationToken) auth).getToken().getTokenValue();

        try {
            authServiceRestClient.post()
                    .uri("/internal/utilisateurs/rejet-email")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenValue)
                    .body(new RejetEmailRequest(
                            demande.getEmail(), demande.getPrenom(), rejet
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            // L'envoi d'email est en best-effort
            org.slf4j.LoggerFactory.getLogger(DemandeInscriptionService.class)
                    .error("Erreur lors de l'envoi de l'email de rejet pour {}", demande.getEmail(), ex);
        }

        demande.setStatutValidation(StatutValidation.REJ);
        demande.setRaisonRejet(rejet);
        demande.setDateTraitement(LocalDateTime.now());
        demande.setTraitePar(keycloakUtils.idKeycloak(auth));

        DemandeInscription sauvegardee= demandeInscriptionRepository.save(demande);
        
        auditService.enregistrer("DemandeInscription", sauvegardee.getIdDemande(), "REJET_INSCRIPTION",
                null, null, "REJ");
                
        return demandeInscriptionMapper.toResponse(sauvegardee);
    }

    private record CreationUtilisateurRequest(
            String username,
            String email,
            String nom,
            String prenom,
            String role
    ){}

    private record RejetEmailRequest(
            String email,
            String prenom,
            String raison
    ){}
}
