package com.clubsport.cotisations;

import com.clubsport.membres.Membre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cotisations")
public class Cotisation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_paiement", nullable = false)
    private LocalDate datePaiement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "membre_id", nullable = false)
    private Membre membre;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal montant;

    protected Cotisation() {
    }

    public Cotisation(LocalDate datePaiement, Membre membre, BigDecimal montant) {
        this.datePaiement = datePaiement;
        this.membre = membre;
        this.montant = montant;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public Membre getMembre() {
        return membre;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void update(LocalDate datePaiement, Membre membre, BigDecimal montant) {
        this.datePaiement = datePaiement;
        this.membre = membre;
        this.montant = montant;
    }
}
