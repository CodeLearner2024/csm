package com.clubsport;

import com.clubsport.assistance.*;
import com.clubsport.cotisations.Cotisation;
import com.clubsport.cotisations.CotisationRepository;
import com.clubsport.membres.*;
import com.clubsport.tracabilite.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AssistanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EvenementRepository evenementRepository;

    @Autowired
    private AssistanceContributionRepository contributionRepository;

    @Autowired
    private JournalActionRepository journalActionRepository;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private CotisationRepository cotisationRepository;

    @Autowired
    private AssistanceService assistanceService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void newEventsDefaultToOpenAndCanBeCreated() throws Exception {
        Membre beneficiaire = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        mockMvc.perform(get("/assistance/evenements"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bénéficiaire")))
                .andExpect(content().string(containsString(
                        "value=\"" + beneficiaire.getId() + "\">Dupont Aline")));

        mockMvc.perform(post("/assistance/evenements")
                        .with(csrf())
                        .param("beneficiaireId", beneficiaire.getId().toString())
                        .param("type", "MALADIE")
                        .param("dateEvenement", LocalDate.now().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/assistance/evenements"))
                .andExpect(flash().attribute("success", "L’événement a été créé."));

        Evenement evenement = evenementRepository.findAll().get(0);
        org.assertj.core.api.Assertions.assertThat(evenement.getStatut()).isEqualTo(EvenementStatut.OUVERT);
        org.assertj.core.api.Assertions.assertThat(evenement.getBeneficiaire())
                .isEqualTo("Dupont Aline");
        org.assertj.core.api.Assertions.assertThat(evenement.getBeneficiaireMembre().getId())
                .isEqualTo(beneficiaire.getId());
        mockMvc.perform(get("/assistance"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dupont Aline")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void recordsContributionForOpenEventWithTodayAsDefaultDate() throws Exception {
        Membre contributeur = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "12345678", "paul@example.com"));
        Evenement evenement = evenementRepository.saveAndFlush(
                new Evenement("Aline Dupont", TypeEvenement.NAISSANCE, LocalDate.now()));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.now(), contributeur, new BigDecimal("5000")));

        mockMvc.perform(get("/assistance"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "value=\"" + LocalDate.now().toString() + "\"")))
                .andExpect(content().string(containsString("Aline Dupont")));
        mockMvc.perform(post("/assistance")
                        .with(csrf())
                        .param("evenementId", evenement.getId().toString())
                        .param("contributeurId", contributeur.getId().toString())
                        .param("montant", "15000")
                        .param("dateContribution", LocalDate.now().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/assistance"))
                .andExpect(flash().attribute(
                        "success", "La contribution d’assistance a été enregistrée."));

        org.assertj.core.api.Assertions.assertThat(assistanceService.totalCollecte(evenement.getId()))
                .isEqualTo(new BigDecimal("15000"));
        AssistanceContribution payment = contributionRepository.findAll().get(0);
        JournalAction journal = journalActionRepository.findAll().stream()
                .filter(row -> row.getEntite() == EntiteJournal.ASSISTANCE)
                .findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(journal.getEntiteId()).isEqualTo(payment.getId());
        org.assertj.core.api.Assertions.assertThat(journal.getAction()).isEqualTo(ActionJournal.CREATION);
        org.assertj.core.api.Assertions.assertThat(journal.getNouveauMontant()).isEqualByComparingTo("15000");
        org.assertj.core.api.Assertions.assertThat(journal.getAncienMontant()).isNull();
        org.assertj.core.api.Assertions.assertThat(journal.getMembre()).isEqualTo("Martin Paul");

        Evenement autreEvenement = evenementRepository.saveAndFlush(
                new Evenement("Paul Martin", TypeEvenement.MALADIE, LocalDate.now()));
        mockMvc.perform(post("/assistance")
                        .with(csrf())
                        .param("evenementId", autreEvenement.getId().toString())
                        .param("contributeurId", contributeur.getId().toString())
                        .param("montant", "7000")
                        .param("dateContribution", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Ce membre a déjà une contribution d’assistance enregistrée à cette date.")));
        org.assertj.core.api.Assertions.assertThat(contributionRepository.count()).isEqualTo(1);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void preventsEventBeneficiaryFromContributingToTheirEvent() throws Exception {
        Membre beneficiaire = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        Evenement evenement = evenementRepository.saveAndFlush(
                new Evenement(beneficiaire, TypeEvenement.MALADIE, LocalDate.now()));

        mockMvc.perform(post("/assistance")
                        .with(csrf())
                        .param("evenementId", evenement.getId().toString())
                        .param("contributeurId", beneficiaire.getId().toString())
                        .param("montant", "15000")
                        .param("dateContribution", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Le bénéficiaire de cet événement ne peut pas contribuer à celui-ci.")));

        org.assertj.core.api.Assertions.assertThat(contributionRepository.count()).isZero();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deletesAssistanceContributionAndRecordsItInTheAuditLog() throws Exception {
        Membre contributeur = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "12345678", "paul@example.com"));
        Evenement evenement = evenementRepository.saveAndFlush(
                new Evenement("Aline Dupont", TypeEvenement.MALADIE, LocalDate.now()));
        Evenement autreEvenement = evenementRepository.saveAndFlush(
                new Evenement("Eric Ndaye", TypeEvenement.NAISSANCE, LocalDate.now()));
        AssistanceContribution contribution = contributionRepository.saveAndFlush(
                new AssistanceContribution(evenement, contributeur, new BigDecimal("15000"), LocalDate.now()));

        mockMvc.perform(get("/assistance/evenements/{id}/contributions", evenement.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Martin Paul")))
                .andExpect(content().string(containsString("/assistance/evenements/"
                        + evenement.getId() + "/contributions/" + contribution.getId() + "/supprimer")));

        mockMvc.perform(post(
                        "/assistance/evenements/{evenementId}/contributions/{contributionId}/supprimer",
                        autreEvenement.getId(), contribution.getId())
                        .with(csrf()))
                .andExpect(status().isNotFound());
        org.assertj.core.api.Assertions.assertThat(contributionRepository.count()).isEqualTo(1);

        mockMvc.perform(post(
                        "/assistance/evenements/{evenementId}/contributions/{contributionId}/supprimer",
                        evenement.getId(), contribution.getId())
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/assistance/evenements/" + evenement.getId() + "/contributions"))
                .andExpect(flash().attribute(
                        "success", "La contribution d’assistance a été supprimée."));

        org.assertj.core.api.Assertions.assertThat(contributionRepository.count()).isZero();
        JournalAction journal = journalActionRepository.findAll().stream()
                .filter(row -> row.getEntite() == EntiteJournal.ASSISTANCE)
                .findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(journal.getEntiteId()).isEqualTo(contribution.getId());
        org.assertj.core.api.Assertions.assertThat(journal.getAction()).isEqualTo(ActionJournal.SUPPRESSION);
        org.assertj.core.api.Assertions.assertThat(journal.getAncienMontant()).isEqualByComparingTo("15000");
        org.assertj.core.api.Assertions.assertThat(journal.getNouveauMontant()).isNull();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void eventAndAssistanceContributionListsArePaginatedByTen() throws Exception {
        Evenement latestEvent = null;
        for (int index = 0; index < 11; index++) {
            latestEvent = evenementRepository.saveAndFlush(new Evenement(
                    "Bénéficiaire " + index, TypeEvenement.MALADIE, LocalDate.now().minusDays(index)));
        }
        Evenement evenement = latestEvent;
        for (int index = 0; index < 11; index++) {
            Membre contributeur = membreRepository.saveAndFlush(new Membre(
                    "Contributeur", String.format("%02d", index),
                    "1234567" + index, "contributor" + index + "@example.com"));
            contributionRepository.saveAndFlush(new AssistanceContribution(
                    evenement, contributeur, new BigDecimal("1000"), LocalDate.now().minusDays(index)));
        }

        mockMvc.perform(get("/assistance/evenements"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 1 sur 2")))
                .andExpect(content().string(containsString("/assistance/evenements?page=1")));
        mockMvc.perform(get("/assistance/evenements").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 2 sur 2")));

        mockMvc.perform(get("/assistance/evenements/{id}/contributions", evenement.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 1 sur 2")))
                .andExpect(content().string(containsString(
                        "/assistance/evenements/" + evenement.getId() + "/contributions?page=1")));
        mockMvc.perform(get("/assistance/evenements/{id}/contributions", evenement.getId())
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 2 sur 2")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void closingHidesEventFromPaymentsAndKeepsItsHistoryAndTotals() throws Exception {
        Membre contributeur = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "12345678", "paul@example.com"));
        Evenement evenement = evenementRepository.saveAndFlush(
                new Evenement("Aline Dupont", TypeEvenement.MALADIE, LocalDate.now()));
        contributionRepository.saveAndFlush(new AssistanceContribution(
                evenement, contributeur, new BigDecimal("25000"), LocalDate.now()));

        mockMvc.perform(get("/assistance/evenements"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("/assistance/evenements/"
                        + evenement.getId() + "/cloturer")));
        mockMvc.perform(post("/assistance/evenements/{id}/cloturer", evenement.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/assistance/evenements"));

        org.assertj.core.api.Assertions.assertThat(
                evenementRepository.findById(evenement.getId()).orElseThrow().getStatut())
                .isEqualTo(EvenementStatut.CLOTURE);

        mockMvc.perform(get("/assistance"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Aline Dupont — Maladie"))));
        mockMvc.perform(get("/assistance/evenements"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun événement ouvert.")))
                .andExpect(content().string(not(containsString("Aline Dupont"))));

        mockMvc.perform(get("/assistance/clotures"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aline Dupont")))
                .andExpect(content().string(containsString("Maladie")))
                .andExpect(content().string(containsString("25.000")))
                .andExpect(content().string(containsString("Détails")));
        mockMvc.perform(get("/assistance/clotures/{id}", evenement.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Martin Paul")))
                .andExpect(content().string(containsString("25.000")));

        mockMvc.perform(post("/assistance")
                        .with(csrf())
                        .param("evenementId", evenement.getId().toString())
                        .param("contributeurId", contributeur.getId().toString())
                        .param("montant", "5000")
                        .param("dateContribution", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cet événement est clôturé.")));

        org.assertj.core.api.Assertions.assertThat(contributionRepository.count()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(assistanceService.totalCollecte(evenement.getId()))
                .isEqualTo(new BigDecimal("25000"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsPaymentForClosedEventAndDoesNotReopenIt() throws Exception {
        Membre contributeur = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "12345678", "paul@example.com"));
        Evenement evenement = evenementRepository.saveAndFlush(
                new Evenement("Aline Dupont", TypeEvenement.DEUIL, LocalDate.now()));
        assistanceService.cloturerEvenement(evenement.getId());

        mockMvc.perform(post("/assistance")
                        .with(csrf())
                        .param("evenementId", evenement.getId().toString())
                        .param("contributeurId", contributeur.getId().toString())
                        .param("montant", "1000")
                        .param("dateContribution", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cet événement est clôturé.")));

        org.assertj.core.api.Assertions.assertThat(contributionRepository.count()).isZero();
        org.assertj.core.api.Assertions.assertThat(
                evenementRepository.findById(evenement.getId()).orElseThrow().getStatut())
                .isEqualTo(EvenementStatut.CLOTURE);
    }
}
