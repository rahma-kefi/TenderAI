package com.tenderai.tenderai_auth.services;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Genere un mot de passe temporaire suffisamment fort pour passer les
 * politiques de mot de passe habituelles, mais qui n'a vocation qu'a etre
 * utilise UNE fois : Keycloak est configure pour exiger un changement au
 * premier login (voir KeycloakAdminService.definirMotDePasseTemporaire).
 */
@Component
public class GenerateurMotDePasse {

    private static final String MAJUSCULES = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String MINUSCULES = "abcdefghijkmnpqrstuvwxyz";
    private static final String CHIFFRES = "23456789";
    private static final String SPECIAUX = "!@#$%&*-_";
    private static final String TOUS = MAJUSCULES + MINUSCULES + CHIFFRES + SPECIAUX;

    private final SecureRandom random = new SecureRandom();

    public String generer() {
        StringBuilder motDePasse = new StringBuilder(12);

        // Garantit au moins un caractere de chaque categorie
        motDePasse.append(tirer(MAJUSCULES));
        motDePasse.append(tirer(MINUSCULES));
        motDePasse.append(tirer(CHIFFRES));
        motDePasse.append(tirer(SPECIAUX));

        for (int i = 4; i < 12; i++) {
            motDePasse.append(tirer(TOUS));
        }

        return melanger(motDePasse.toString());
    }

    private char tirer(String source) {
        return source.charAt(random.nextInt(source.length()));
    }

    private String melanger(String source) {
        char[] caracteres = source.toCharArray();
        for (int i = caracteres.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char tmp = caracteres[i];
            caracteres[i] = caracteres[j];
            caracteres[j] = tmp;
        }
        return new String(caracteres);
    }
}
