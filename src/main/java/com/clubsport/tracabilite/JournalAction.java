package com.clubsport.tracabilite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "journal_actions")
public class JournalAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Instant dateOperation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EntiteJournal entite;

    @Column(nullable = false)
    private Long entiteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActionJournal action;

    @Column(nullable = false, length = 255)
    private String utilisateur;

    @Column(length = 45)
    private String adresseIp;

    @Column(length = 1000)
    private String userAgent;

    @Column(length = 255)
    private String membre;

    @Column(precision = 12, scale = 0)
    private BigDecimal ancienMontant;

    @Column(precision = 12, scale = 0)
    private BigDecimal nouveauMontant;

    protected JournalAction() {
    }

    public JournalAction(
            EntiteJournal entite,
            Long entiteId,
            ActionJournal action,
            ContexteJournal contexte,
            String membre,
            BigDecimal ancienMontant,
            BigDecimal nouveauMontant) {
        this.dateOperation = Instant.now();
        this.entite = entite;
        this.entiteId = entiteId;
        this.action = action;
        this.utilisateur = contexte.utilisateur();
        this.adresseIp = contexte.adresseIp();
        this.userAgent = contexte.userAgent();
        this.membre = membre;
        this.ancienMontant = ancienMontant;
        this.nouveauMontant = nouveauMontant;
    }

    public Long getId() { return id; }
    public Instant getDateOperation() { return dateOperation; }
    public EntiteJournal getEntite() { return entite; }
    public Long getEntiteId() { return entiteId; }
    public ActionJournal getAction() { return action; }
    public String getUtilisateur() { return utilisateur; }
    public String getAdresseIp() { return adresseIp; }
    public String getUserAgent() { return userAgent; }
    public String getMembre() { return membre; }
    public BigDecimal getAncienMontant() { return ancienMontant; }
    public BigDecimal getNouveauMontant() { return nouveauMontant; }
}
