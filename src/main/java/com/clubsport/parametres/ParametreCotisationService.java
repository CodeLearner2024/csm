package com.clubsport.parametres;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class ParametreCotisationService {

    private static final long SINGLETON_ID = 1L;

    private final ParametreCotisationRepository repository;

    public ParametreCotisationService(ParametreCotisationRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Optional<ParametreCotisation> findCurrent() {
        return repository.findById(SINGLETON_ID);
    }

    public ParametreCotisation save(ParametresForm form) {
        ParametreCotisation parameter = repository.findById(SINGLETON_ID)
                .orElseGet(() -> new ParametreCotisation(
                        SINGLETON_ID,
                        form.getNomClub(),
                        form.getDateDebutCycle(),
                        form.getMontant()));
        parameter.update(form.getNomClub(), form.getDateDebutCycle(), form.getMontant());
        return repository.save(parameter);
    }
}
