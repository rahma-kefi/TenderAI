package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.entities.Audit;
import com.tenderai.tenderai_backend.repositories.AuditRepository;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {
    private final AuditRepository auditRepository;
    private final AuditorAware<String> auditorAware;

    public AuditService(AuditRepository auditRepository,AuditorAware<String> auditorAware){
        this.auditRepository=auditRepository;
        this.auditorAware=auditorAware;
    }

    @Transactional
    public void enregistrer(String nomEntite, Long idEntite, String action,
                            String champModifie, String ancienneValeur, String nouvelleValeur) {
        enregistrerAvecUtilisateur(nomEntite, idEntite, action, champModifie, ancienneValeur,
                nouvelleValeur, null);
    }

    @Transactional
    public void enregistrerAvecUtilisateur(String nomEntite, Long idEntite, String action,
                                           String champModifie, String ancienneValeur, String nouvelleValeur, String utilisateurSpecifique) {
        Audit audit = Audit.builder()
                .nomEntite(nomEntite)
                .idEntite(idEntite)
                .action(action)
                .champModifie(champModifie)
                .ancienneValeur(ancienneValeur)
                .nouvelleValeur(nouvelleValeur)
                .utilisateur(utilisateurSpecifique != null ? utilisateurSpecifique : auditorAware.getCurrentAuditor().orElse("SYSTEM"))
                .build();
        auditRepository.save(audit);
    }

    @Transactional(readOnly = true)
    public List<Audit> historique(String nomEntite, Long idEntite) {
        return auditRepository.findByNomEntiteAndIdEntiteOrderByDateActionDesc(nomEntite, idEntite);
    }

    @Transactional(readOnly = true)
    public List<Audit> listerTout() {
        return auditRepository.findAllByOrderByDateActionDesc();
    }

}
