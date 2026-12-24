package com.clubsport.comptes;

import com.clubsport.membres.Membre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.time.LocalDateTime;

@Entity
@Table(name = "utilisateurs")
public class Utilisateur implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoleUtilisateur role = RoleUtilisateur.MEMBRE;

    @Column(nullable = false)
    private boolean actif;

    @Column(nullable = false)
    private boolean changementMotDePasseObligatoire = true;

    @Column(nullable = false)
    private int echecsConnexion;

    private LocalDateTime verrouilleJusquA;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "membre_id", nullable = false, unique = true)
    private Membre membre;

    protected Utilisateur() {
    }

    public Utilisateur(String email, String motDePasse, Membre membre) {
        this.email = email;
        this.motDePasse = motDePasse;
        this.membre = membre;
        this.role = RoleUtilisateur.MEMBRE;
        this.actif = true;
        this.changementMotDePasseObligatoire = true;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public RoleUtilisateur getRole() {
        return role;
    }

    public boolean isActif() {
        return actif;
    }

    public boolean isChangementMotDePasseObligatoire() {
        return changementMotDePasseObligatoire;
    }

    public Membre getMembre() {
        return membre;
    }

    public void activer() {
        actif = true;
    }

    public void changerEmail(String email) {
        this.email = email;
    }

    public void changerMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
        this.changementMotDePasseObligatoire = false;
        this.echecsConnexion = 0;
        this.verrouilleJusquA = null;
    }

    public void reinitialiserMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
        this.changementMotDePasseObligatoire = true;
        this.echecsConnexion = 0;
        this.verrouilleJusquA = null;
        this.actif = true;
    }

    public void enregistrerEchecConnexion(LocalDateTime maintenant) {
        if (verrouilleJusquA != null && !verrouilleJusquA.isAfter(maintenant)) {
            echecsConnexion = 0;
            verrouilleJusquA = null;
        }
        echecsConnexion++;
        if (echecsConnexion >= 5) {
            verrouilleJusquA = maintenant.plusMinutes(15);
        }
    }

    public void reinitialiserEchecsConnexion() {
        echecsConnexion = 0;
        verrouilleJusquA = null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return motDePasse;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return actif;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return verrouilleJusquA == null || !verrouilleJusquA.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
}
