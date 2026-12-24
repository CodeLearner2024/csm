package com.clubsport.assistance;

public enum TypeEvenement {
    DEUIL("Deuil"),
    MALADIE("Maladie"),
    NAISSANCE("Naissance"),
    MARIAGE("Mariage"),
    AUTRE("Autre");

    private final String libelle;

    TypeEvenement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
