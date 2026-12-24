package com.clubsport.membres;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class MembreForm {

    private Long id;

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(min = 2, max = 50, message = "Le nom doit contenir entre 2 et 50 caractères.")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(min = 2, max = 50, message = "Le prénom doit contenir entre 2 et 50 caractères.")
    private String prenom;

    @NotBlank(message = "Le contact est obligatoire.")
    @Pattern(
            regexp = "^(?=(?:\\D*\\d){8,15}\\D*$)\\+?[0-9 ]+$",
            message = "Le contact doit contenir de 8 à 15 chiffres (le signe + initial et les espaces sont autorisés).")
    private String contact;

    @NotBlank(message = "L’adresse e-mail est obligatoire.")
    @Email(message = "Veuillez saisir une adresse e-mail valide.")
    @Size(max = 100, message = "L’adresse e-mail ne peut pas dépasser 100 caractères.")
    private String email;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
