package com.clubsport.assistance;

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
@Table(name = "assistance_contributions")
public class AssistanceContribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evenement_id", nullable = false)
    private Evenement evenement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contributeur_id", nullable = false)
    private Membre contributeur;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal montant;

    @Column(nullable = false)
    private LocalDate dateContribution;

    protected AssistanceContribution() {
    }

    public AssistanceContribution(
            Evenement evenement, Membre contributeur, BigDecimal montant, LocalDate dateContribution) {
        this.evenement = evenement;
        this.contributeur = contributeur;
        this.montant = montant;
        this.dateContribution = dateContribution;
    }

    public Long getId() {
        return id;
    }

    public Evenement getEvenement() {
        return evenement;
    }

    public Membre getContributeur() {
        return contributeur;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public LocalDate getDateContribution() {
        return dateContribution;
    }
}
