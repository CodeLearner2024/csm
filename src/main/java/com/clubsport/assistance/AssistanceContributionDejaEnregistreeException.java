package com.clubsport.assistance;

public class AssistanceContributionDejaEnregistreeException extends RuntimeException {

    public AssistanceContributionDejaEnregistreeException() {
        super("Ce membre a déjà une contribution d’assistance enregistrée à cette date.");
    }
}
