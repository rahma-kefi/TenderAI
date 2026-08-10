package com.tenderai.tenderai_backend.exception;

public class DemandeInscriptionDejaExistanteException extends RuntimeException{
    public DemandeInscriptionDejaExistanteException(String message){
        super(message);
    }
}
