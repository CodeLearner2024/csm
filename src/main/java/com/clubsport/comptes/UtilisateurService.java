package com.clubsport.comptes;

import com.clubsport.membres.Membre;
import com.clubsport.membres.MembreRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@Transactional
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final MembreRepository membreRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurService(
            UtilisateurRepository utilisateurRepository,
            MembreRepository membreRepository,
            PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.membreRepository = membreRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Utilisateur creerPourMembre(Membre membre) {
        return utilisateurRepository.save(new Utilisateur(
                membre.getEmail(), passwordEncoder.encode("1234"), membre));
    }

    public void synchroniserEmail(Membre membre) {
        utilisateurRepository.findByMembre_Id(membre.getId())
                .ifPresent(utilisateur ->
                        utilisateur.changerEmail(membre.getEmail().trim().toLowerCase(Locale.ROOT)));
    }

    public void reinitialiserMotDePasse(long membreId) {
        Utilisateur utilisateur = utilisateurRepository.findByMembre_Id(membreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        utilisateur.reinitialiserMotDePasse(passwordEncoder.encode("1234"));
        utilisateurRepository.save(utilisateur);
    }

    @Transactional(readOnly = true)
    public Utilisateur findByEmail(String email) {
        return utilisateurRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    public Utilisateur findByMembreId(long membreId) {
        return utilisateurRepository.findByMembre_Id(membreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public void enregistrerEchecConnexion(String email) {
        utilisateurRepository.findByEmailIgnoreCase(email)
                .ifPresent(utilisateur -> utilisateur.enregistrerEchecConnexion(LocalDateTime.now()));
    }

    public void reinitialiserEchecsConnexion(String email) {
        utilisateurRepository.findByEmailIgnoreCase(email).ifPresent(utilisateur -> {
            utilisateur.reinitialiserEchecsConnexion();
            utilisateurRepository.save(utilisateur);
        });
    }

    public Utilisateur changerMotDePasse(Utilisateur utilisateur, String nouveauMotDePasse) {
        utilisateur.changerMotDePasse(passwordEncoder.encode(nouveauMotDePasse));
        return utilisateurRepository.save(utilisateur);
    }

    public boolean motDePasseActuelValide(Utilisateur utilisateur, String motDePasse) {
        return motDePasse != null && passwordEncoder.matches(motDePasse, utilisateur.getPassword());
    }

    public boolean emailDisponible(String email, Long membreId) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        boolean usedByAnotherMember = membreRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, membreId);
        boolean usedByAnotherAccount = utilisateurRepository.findByEmailIgnoreCase(normalizedEmail)
                .map(utilisateur -> !utilisateur.getMembre().getId().equals(membreId))
                .orElse(false);
        return !usedByAnotherMember && !usedByAnotherAccount;
    }

    public Utilisateur modifierProfil(Utilisateur utilisateur, ProfilMembreForm form) {
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        utilisateur.getMembre().updateDetails(
                form.getNom().trim(),
                form.getPrenom().trim(),
                form.getContact().trim(),
                email);
        utilisateur.changerEmail(email);
        return utilisateurRepository.save(utilisateur);
    }
}
