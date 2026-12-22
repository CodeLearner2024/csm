package com.clubsport;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CotisationService {

    private final CotisationRepository cotisationRepository;
    private final MembreRepository membreRepository;

    public CotisationService(CotisationRepository cotisationRepository, MembreRepository membreRepository) {
        this.cotisationRepository = cotisationRepository;
        this.membreRepository = membreRepository;
    }

    @Transactional(readOnly = true)
    public List<Cotisation> findAll() {
        return cotisationRepository.findAllByOrderByDatePaiementDescIdDesc();
    }

    @Transactional(readOnly = true)
    public BigDecimal totalMontants() {
        return Optional.ofNullable(cotisationRepository.sumMontants()).orElse(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public boolean membreExists(Long membreId) {
        return membreId != null && membreRepository.existsById(membreId);
    }

    public Cotisation create(CotisationForm form) {
        Membre membre = membreRepository.findById(form.getMembreId())
                .orElseThrow(() -> new IllegalArgumentException("Le membre sélectionné n’existe plus."));
        return cotisationRepository.save(
                new Cotisation(form.getDatePaiement(), membre, form.getMontant()));
    }
}
