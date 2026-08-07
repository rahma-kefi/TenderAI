package com.tenderai.tenderai_auth.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String expediteur;
    private final String urlFrontend;

    public EmailService(JavaMailSender mailSender,
                        @Value("${spring.mail.username}") String expediteur,
                        @Value("${tenderai.frontend.base-url}") String urlFrontend) {
        this.mailSender = mailSender;
        this.expediteur = expediteur;
        this.urlFrontend = urlFrontend;
    }

    /**
     * Best-effort : si l'envoi echoue, on logue mais on NE relance PAS
     * d'exception. Le compte Keycloak existe deja a ce stade ; faire echouer
     * toute la requete d'approbation a cause d'un souci SMTP laisserait la
     * demande dans un etat incoherent (compte cree, admin averti d'un echec
     * global). Un lien "renvoyer les identifiants" cote admin est la vraie
     * solution long terme si l'email echoue souvent.
     */
    public void envoyerIdentifiantsTemporaires(String destinataire, String prenom, String username, String motDePasseTemporaire) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(expediteur);
        message.setTo(destinataire);
        message.setSubject("Votre compte TenderAI a été créé");
        message.setText("""
                Bonjour %s,

                Votre demande d'inscription à TenderAI a été approuvée. Votre compte est prêt.

                Identifiant : %s
                Mot de passe temporaire : %s

                Ce mot de passe est à usage unique : il vous sera demandé de le changer
                dès votre première connexion, sur %s

                Cordialement,
                L'équipe TenderAI
                """.formatted(prenom, username, motDePasseTemporaire, urlFrontend));

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            org.slf4j.LoggerFactory.getLogger(EmailService.class)
                    .error("Échec de l'envoi de l'email d'identifiants à {} (compte Keycloak déjà créé)", destinataire, ex);
        }
    }

    public void envoyerNotificationRejet(String destinataire, String prenom, String raison) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(expediteur);
        message.setTo(destinataire);
        message.setSubject("Votre demande d'inscription à TenderAI");
        message.setText("""
                Bonjour %s,

                Nous avons bien reçu votre demande d'inscription à TenderAI.
                Malheureusement, nous ne pouvons pas y donner suite pour le moment.

                Motif : %s

                Cordialement,
                L'équipe TenderAI
                """.formatted(prenom, raison));

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            org.slf4j.LoggerFactory.getLogger(EmailService.class)
                    .error("Échec de l'envoi de l'email de rejet à {}", destinataire, ex);
        }
    }
}
