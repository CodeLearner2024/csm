package com.clubsport.membres;

import com.clubsport.comptes.UtilisateurRepository;
import com.clubsport.comptes.UtilisateurService;
import com.clubsport.cotisations.CotisationRepository;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class MembreService {

    private final MembreRepository membreRepository;
    private final CotisationRepository cotisationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurService utilisateurService;

    public MembreService(
            MembreRepository membreRepository,
            CotisationRepository cotisationRepository,
            UtilisateurRepository utilisateurRepository,
            UtilisateurService utilisateurService) {
        this.membreRepository = membreRepository;
        this.cotisationRepository = cotisationRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.utilisateurService = utilisateurService;
    }

    @Transactional(readOnly = true)
    public List<Membre> findAll() {
        return membreRepository.findAll(Sort.by(Sort.Order.asc("nom"), Sort.Order.asc("prenom")));
    }

    @Transactional(readOnly = true)
    public List<Membre> searchByName(String query) {
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            return findAll();
        }
        Sort sort = Sort.by(Sort.Order.asc("nom"), Sort.Order.asc("prenom"));
        return membreRepository.findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCase(
                normalizedQuery, normalizedQuery, sort);
    }

    @Transactional(readOnly = true)
    public Page<Membre> searchByName(String query, Pageable pageable) {
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            return membreRepository.findAll(pageable);
        }
        return membreRepository.findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCase(
                normalizedQuery, normalizedQuery, pageable);
    }

    @Transactional(readOnly = true)
    public long count() {
        return membreRepository.count();
    }

    @Transactional(readOnly = true)
    public boolean exists(long id) {
        return membreRepository.existsById(id);
    }

    @Transactional(readOnly = true)
    public Membre findById(long id) {
        return membreRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public boolean emailExistsForAnotherMember(String email, Long id) {
        String normalizedEmail = email.trim();
        return id == null
                ? membreRepository.existsByEmailIgnoreCase(normalizedEmail)
                : membreRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id);
    }

    public Membre create(MembreForm form) {
        Membre membre = new Membre(
                normalize(form.getNom()),
                normalize(form.getPrenom()),
                normalize(form.getContact()),
                normalizeEmail(form.getEmail()));
        Membre saved = membreRepository.save(membre);
        utilisateurService.creerPourMembre(saved);
        return saved;
    }

    public Membre update(long id, MembreForm form) {
        Membre membre = findById(id);
        membre.updateDetails(
                normalize(form.getNom()),
                normalize(form.getPrenom()),
                normalize(form.getContact()),
                normalizeEmail(form.getEmail()));
        Membre saved = membreRepository.save(membre);
        utilisateurService.synchroniserEmail(saved);
        return saved;
    }

    public boolean delete(long id) {
        Membre membre = findById(id);
        if (cotisationRepository.existsByMembre_Id(membre.getId())) {
            return false;
        }
        utilisateurRepository.deleteByMembre_Id(membre.getId());
        membreRepository.delete(membre);
        return true;
    }

    private String normalize(String value) {
        return value.trim();
    }

    private String normalizeEmail(String email) {
        return normalize(email).toLowerCase(Locale.ROOT);
    }
}
