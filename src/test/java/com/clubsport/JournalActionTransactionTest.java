package com.clubsport;

import com.clubsport.assistance.*;
import com.clubsport.cotisations.*;
import com.clubsport.membres.*;
import com.clubsport.tracabilite.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class JournalActionTransactionTest {

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private CotisationRepository cotisationRepository;

    @Autowired
    private JournalActionRepository journalActionRepository;

    @Autowired
    private CotisationService cotisationService;

    @Test
    void auditFailureRollsBackPaymentCreationInSameTransaction() {
        long paymentCountBefore = cotisationRepository.count();
        long journalCountBefore = journalActionRepository.count();
        Membre membre = membreRepository.saveAndFlush(new Membre(
                "Rollback", "Test", "12345678", UUID.randomUUID() + "@example.com"));
        CotisationForm form = new CotisationForm();
        form.setDatePaiement(LocalDate.now());
        form.setMembreId(membre.getId());
        form.setMontant(new BigDecimal("1234"));
        ContexteJournal invalidAuditContext = new ContexteJournal(
                "test-admin", "127.0.0.1", "x".repeat(1001));
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        assertThatThrownBy(() -> transaction.executeWithoutResult(status ->
                cotisationService.create(form, invalidAuditContext)))
                .isInstanceOf(DataAccessException.class);

        assertThat(cotisationRepository.count()).isEqualTo(paymentCountBefore);
        assertThat(journalActionRepository.count()).isEqualTo(journalCountBefore);
        membreRepository.delete(membre);
    }
}
