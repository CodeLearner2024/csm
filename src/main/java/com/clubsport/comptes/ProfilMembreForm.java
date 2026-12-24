package com.clubsport.comptes;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class ProfilMembreForm {

    @NotBlank(message = "Le nom est obligatoire.")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    private String prenom;

    @NotBlank(message = "Le contact est obligatoire.")
    private String contact;

    @NotBlank(message = "L’adresse e-mail est obligatoire.")
    @Email(message = "Saisissez une adresse e-mail valide.")
    private String email;

    private String motDePasseActuel;

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMotDePasseActuel() { return motDePasseActuel; }
    public void setMotDePasseActuel(String motDePasseActuel) { this.motDePasseActuel = motDePasseActuel; }
}
