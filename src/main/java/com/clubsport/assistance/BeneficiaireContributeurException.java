package com.clubsport.assistance;

public class BeneficiaireContributeurException extends RuntimeException {

    public BeneficiaireContributeurException() {
        super("Le bénéficiaire de cet événement ne peut pas contribuer à celui-ci.");
    }
}
