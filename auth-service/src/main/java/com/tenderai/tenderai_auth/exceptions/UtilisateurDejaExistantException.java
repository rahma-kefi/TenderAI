package com.tenderai.tenderai_auth.exceptions;

public class UtilisateurDejaExistantException extends RuntimeException {
    public UtilisateurDejaExistantException(String message){
        super(message);
    }
}
