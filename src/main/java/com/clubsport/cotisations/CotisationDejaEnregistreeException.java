package com.clubsport.cotisations;

public class CotisationDejaEnregistreeException extends RuntimeException {

    public CotisationDejaEnregistreeException() {
        super("Ce membre a déjà une cotisation enregistrée à cette date.");
    }
}
