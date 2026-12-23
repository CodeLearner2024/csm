package com.clubsport;

public class EvenementClotureException extends RuntimeException {

    public EvenementClotureException() {
        super("Cet événement est clôturé.");
    }
}
