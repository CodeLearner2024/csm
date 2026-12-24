package com.clubsport.membres;

import com.clubsport.comptes.Utilisateur;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "membres")
public class Membre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String nom;

    @Column(nullable = false, length = 50)
    private String prenom;

    @Column(nullable = false, length = 30)
    private String contact;

    @Column(nullable = false, length = 100, unique = true)
    private String email;

    protected Membre() {
    }

    public Membre(String nom, String prenom, String contact, String email) {
        this.nom = nom;
        this.prenom = prenom;
        this.contact = contact;
        this.email = email;
    }

    public void updateDetails(String nom, String prenom, String contact, String email) {
        this.nom = nom;
        this.prenom = prenom;
        this.contact = contact;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getContact() {
        return contact;
    }

    public String getEmail() {
        return email;
    }
}
