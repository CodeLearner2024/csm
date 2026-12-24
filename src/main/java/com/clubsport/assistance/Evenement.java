package com.clubsport.assistance;

import com.clubsport.membres.Membre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;

@Entity
@Table(name = "assistance_evenements")
public class Evenement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String beneficiaire;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "beneficiaire_membre_id")
    private Membre beneficiaireMembre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeEvenement type;

    @Column(nullable = false)
    private LocalDate dateEvenement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'OUVERT'")
    @ColumnDefault("'OUVERT'")
    private EvenementStatut statut = EvenementStatut.OUVERT;

    protected Evenement() {
    }

    public Evenement(String beneficiaire, TypeEvenement type, LocalDate dateEvenement) {
        this.beneficiaire = beneficiaire;
        this.type = type;
        this.dateEvenement = dateEvenement;
        this.statut = EvenementStatut.OUVERT;
    }

    public Evenement(Membre beneficiaire, TypeEvenement type, LocalDate dateEvenement) {
        this.beneficiaireMembre = beneficiaire;
        this.beneficiaire = beneficiaire.getNom() + " " + beneficiaire.getPrenom();
        this.type = type;
        this.dateEvenement = dateEvenement;
        this.statut = EvenementStatut.OUVERT;
    }

    public void cloturer() {
        statut = EvenementStatut.CLOTURE;
    }

    public Long getId() {
        return id;
    }

    public String getBeneficiaire() {
        return beneficiaireMembre == null
                ? beneficiaire
                : beneficiaireMembre.getNom() + " " + beneficiaireMembre.getPrenom();
    }

    public Membre getBeneficiaireMembre() {
        return beneficiaireMembre;
    }

    public TypeEvenement getType() {
        return type;
    }

    public LocalDate getDateEvenement() {
        return dateEvenement;
    }

    public EvenementStatut getStatut() {
        return statut;
    }
}
