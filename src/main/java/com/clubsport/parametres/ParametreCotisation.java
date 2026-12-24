package com.clubsport.parametres;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "parametres_cotisation")
public class ParametreCotisation {

    @Id
    private Long id;

    @Column(name = "nom_club", length = 120)
    private String nomClub;

    @Column(name = "date_debut_cycle", nullable = false)
    private LocalDate dateDebutCycle;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    protected ParametreCotisation() {
    }

    public ParametreCotisation(Long id, String nomClub, LocalDate dateDebutCycle, BigDecimal montant) {
        this.id = id;
        this.nomClub = nomClub;
        this.dateDebutCycle = dateDebutCycle;
        this.montant = montant;
    }

    public ParametreCotisation(Long id, LocalDate dateDebutCycle, BigDecimal montant) {
        this(id, null, dateDebutCycle, montant);
    }

    public void update(String nomClub, LocalDate dateDebutCycle, BigDecimal montant) {
        this.nomClub = nomClub;
        this.dateDebutCycle = dateDebutCycle;
        this.montant = montant;
    }

    public void update(LocalDate dateDebutCycle, BigDecimal montant) {
        update(nomClub, dateDebutCycle, montant);
    }

    public Long getId() {
        return id;
    }

    public String getNomClub() {
        return nomClub;
    }

    public LocalDate getDateDebutCycle() {
        return dateDebutCycle;
    }

    public BigDecimal getMontant() {
        return montant;
    }
}
