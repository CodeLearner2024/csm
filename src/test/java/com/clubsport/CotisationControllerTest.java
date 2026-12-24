package com.clubsport;

import com.clubsport.cotisations.*;
import com.clubsport.membres.*;
import com.clubsport.tracabilite.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Sort;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.hamcrest.Matchers.containsString;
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
class CotisationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private CotisationRepository cotisationRepository;

    @Autowired
    private JournalActionRepository journalActionRepository;

    @Autowired
    private CotisationService cotisationService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsContributionAndUpdatesDashboardTotal() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        mockMvc.perform(get("/cotisations"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune cotisation pour le moment.")))
                .andExpect(content().string(containsString("name=\"datePaiement\"")))
                .andExpect(content().string(containsString("value=\"" + LocalDate.now() + "\"")))
                .andExpect(content().string(containsString("Dupont Aline")));

        mockMvc.perform(post("/cotisations")
                        .with(csrf())
                        .param("datePaiement", LocalDate.now().minusDays(1).toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "5000"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/cotisations")
                        .with(csrf())
                        .param("datePaiement", LocalDate.now().toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "25000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cotisations"))
                .andExpect(flash().attribute("success", "La cotisation a été enregistrée avec succès."));

        mockMvc.perform(post("/cotisations")
                        .with(csrf())
                        .param("datePaiement", LocalDate.now().toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "3000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Ce membre a déjà une cotisation enregistrée à cette date.")));
        org.assertj.core.api.Assertions.assertThat(cotisationRepository.count()).isEqualTo(2);

        String listPage = mockMvc.perform(get("/cotisations"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("25.000")))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(listPage.indexOf(LocalDate.now().format(
                        java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))))
                .isLessThan(listPage.indexOf(LocalDate.now().minusDays(1).format(
                        java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">30.000</span>")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsEditingCotisationToDuplicateMemberAndDate() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        LocalDate date = LocalDate.now();
        Cotisation first = cotisationRepository.saveAndFlush(
                new Cotisation(date, membre, new java.math.BigDecimal("1000")));
        Cotisation second = cotisationRepository.saveAndFlush(
                new Cotisation(date.minusDays(1), membre, new java.math.BigDecimal("2000")));

        mockMvc.perform(post("/cotisations/{id}", second.getId())
                        .with(csrf())
                        .param("datePaiement", date.toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "2000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Ce membre a déjà une cotisation enregistrée à cette date.")));

        org.assertj.core.api.Assertions.assertThat(cotisationRepository.findById(first.getId()).orElseThrow()
                .getDatePaiement()).isEqualTo(date);
        org.assertj.core.api.Assertions.assertThat(cotisationRepository.findById(second.getId()).orElseThrow()
                .getDatePaiement()).isEqualTo(date.minusDays(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void monthlyChartShowsCalendarYearTotalsAndOmitsFutureMonths() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        YearMonth currentMonth = YearMonth.now();
        YearMonth firstMonth = currentMonth.withMonth(1);
        cotisationRepository.saveAndFlush(new Cotisation(firstMonth.minusMonths(1).atEndOfMonth(),
                membre, new java.math.BigDecimal("99999")));
        if (currentMonth.getMonthValue() > 1) {
            cotisationRepository.saveAndFlush(new Cotisation(
                    firstMonth.atDay(1), membre, new java.math.BigDecimal("120000")));
        }
        cotisationRepository.saveAndFlush(new Cotisation(
                currentMonth.atDay(1), membre, new java.math.BigDecimal("150000")));
        cotisationRepository.saveAndFlush(new Cotisation(
                currentMonth.atEndOfMonth(), membre, new java.math.BigDecimal("25000")));
        if (currentMonth.getMonthValue() < 12) {
            cotisationRepository.saveAndFlush(new Cotisation(
                    currentMonth.plusMonths(1).atDay(1), membre, new java.math.BigDecimal("88888")));
        }

        MonthlyContributionChart chart = cotisationService.monthlyTotals(currentMonth);

        org.assertj.core.api.Assertions.assertThat(chart.labels()).hasSize(12)
                .startsWith("janvier " + currentMonth.getYear())
                .endsWith("décembre " + currentMonth.getYear());
        org.assertj.core.api.Assertions.assertThat(chart.values()).hasSize(12);
        for (int month = 0; month < currentMonth.getMonthValue() - 1; month++) {
            java.math.BigDecimal expected = month == 0
                    ? new java.math.BigDecimal("120000")
                    : java.math.BigDecimal.ZERO;
            org.assertj.core.api.Assertions.assertThat(chart.values().get(month)).isEqualTo(expected);
        }
        org.assertj.core.api.Assertions.assertThat(chart.values().get(currentMonth.getMonthValue() - 1))
                .isEqualTo(new java.math.BigDecimal("175000"));
        if (currentMonth.getMonthValue() < 12) {
            org.assertj.core.api.Assertions.assertThat(chart.values().subList(currentMonth.getMonthValue(), 12))
                    .containsOnlyNulls();
        }

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cotisations par mois")))
                .andExpect(content().string(containsString("/js/chart.4.4.7.min.js")))
                .andExpect(content().string(containsString("Total cotisé :")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsZeroAndNegativeAmountsAndKeepsDialogOpen() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        for (String amount : new String[]{"0", "-1"}) {
            mockMvc.perform(post("/cotisations")
                            .with(csrf())
                            .param("datePaiement", LocalDate.now().toString())
                            .param("membreId", membre.getId().toString())
                            .param("montant", amount))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("data-open=\"true\"")))
                    .andExpect(content().string(containsString("Le montant doit être strictement supérieur à zéro.")));
        }
        org.assertj.core.api.Assertions.assertThat(cotisationRepository.count()).isZero();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsFuturePaymentDate() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        mockMvc.perform(post("/cotisations")
                        .with(csrf())
                        .param("datePaiement", LocalDate.now().plusDays(1).toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "1000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La date du paiement ne peut pas être dans le futur.")));

        org.assertj.core.api.Assertions.assertThat(cotisationRepository.count()).isZero();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsMissingMember() throws Exception {
        mockMvc.perform(post("/cotisations")
                        .with(csrf())
                        .param("datePaiement", LocalDate.now().toString())
                        .param("membreId", "999999")
                        .param("montant", "1000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Le membre sélectionné n’existe pas.")))
                .andExpect(content().string(containsString("data-open=\"true\"")));

        org.assertj.core.api.Assertions.assertThat(cotisationRepository.count()).isZero();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void filtersContributionsByMemberNameOrFirstName() throws Exception {
        Membre aline = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        Membre paul = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "87654321", "paul@example.com"));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.now(), aline, new java.math.BigDecimal("1000")));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.now().minusDays(1), paul, new java.math.BigDecimal("2000")));

        mockMvc.perform(get("/cotisations").param("q", "aline"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<td>Dupont Aline</td>")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("<td>Martin Paul</td>"))))
                .andExpect(content().string(containsString("value=\"aline\"")));

        mockMvc.perform(get("/cotisations").param("q", "mart"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<td>Martin Paul</td>")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("<td>Dupont Aline</td>"))));

        mockMvc.perform(get("/cotisations").param("q", "absent"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Aucune cotisation ne correspond à cette recherche.")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void editsContributionAndUpdatesDashboardTotalsAndChart() throws Exception {
        Membre aline = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        Membre paul = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "87654321", "paul@example.com"));
        Cotisation cotisation = cotisationRepository.saveAndFlush(new Cotisation(
                YearMonth.now().minusMonths(1).atDay(15), aline, new java.math.BigDecimal("1000")));

        mockMvc.perform(get("/cotisations/{id}/modifier", cotisation.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Modifier la cotisation")))
                .andExpect(content().string(containsString("value=\"1000\"")))
                .andExpect(content().string(containsString("value=\"" + aline.getId() + "\" selected")));

        mockMvc.perform(post("/cotisations/{id}", cotisation.getId())
                        .with(csrf())
                        .param("datePaiement", LocalDate.now().toString())
                        .param("membreId", paul.getId().toString())
                        .param("montant", "9000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cotisations"));

        mockMvc.perform(get("/cotisations").param("q", "paul"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("9.000")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("<td>Dupont Aline</td>"))));
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">9.000</span>")));
        YearMonth currentMonth = YearMonth.now();
        MonthlyContributionChart chart = cotisationService.monthlyTotals(currentMonth);
        if (currentMonth.getMonthValue() > 1) {
            org.assertj.core.api.Assertions.assertThat(chart.values().get(currentMonth.getMonthValue() - 2))
                    .isEqualTo(java.math.BigDecimal.ZERO);
        }
        org.assertj.core.api.Assertions.assertThat(chart.values().get(currentMonth.getMonthValue() - 1))
                .isEqualTo(new java.math.BigDecimal("9000"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsInvalidContributionEditAndKeepsDialogOpen() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        Cotisation cotisation = cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.now(), membre, new java.math.BigDecimal("1000")));

        mockMvc.perform(post("/cotisations/{id}", cotisation.getId())
                        .with(csrf())
                        .param("datePaiement", LocalDate.now().plusDays(1).toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString(
                        "La date du paiement ne peut pas être dans le futur.")))
                .andExpect(content().string(containsString(
                        "Le montant doit être strictement supérieur à zéro.")));

        org.assertj.core.api.Assertions.assertThat(cotisationRepository.findById(cotisation.getId()).orElseThrow()
                .getMontant()).isEqualTo(new java.math.BigDecimal("1000"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deletesContributionWithCsrfAndUpdatesDashboardTotalsAndChart() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        Cotisation cotisation = cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.now(), membre, new java.math.BigDecimal("7000")));

        mockMvc.perform(get("/cotisations"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("delete-contribution-confirm-dialog")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("/cotisations/" + cotisation.getId() + "/supprimer")));

        mockMvc.perform(post("/cotisations/{id}/supprimer", cotisation.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cotisations"));

        org.assertj.core.api.Assertions.assertThat(cotisationRepository.existsById(cotisation.getId())).isFalse();
        org.assertj.core.api.Assertions.assertThat(cotisationService.totalMontants())
                .isEqualTo(java.math.BigDecimal.ZERO);
        org.assertj.core.api.Assertions.assertThat(cotisationService.monthlyTotals(YearMonth.now()).values()
                .get(YearMonth.now().getMonthValue() - 1))
                .isEqualTo(java.math.BigDecimal.ZERO);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void recordsCreateEditAndDeleteAndKeepsAuditAfterPaymentDeletion() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        var requestDetails = (org.springframework.test.web.servlet.request.RequestPostProcessor) request -> {
            request.setRemoteAddr("203.0.113.17");
            return request;
        };

        mockMvc.perform(post("/cotisations")
                        .with(csrf()).with(requestDetails).header("User-Agent", "audit-test")
                        .param("datePaiement", LocalDate.now().toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "1000"))
                .andExpect(status().is3xxRedirection());
        Cotisation cotisation = cotisationRepository.findAll().get(0);

        mockMvc.perform(post("/cotisations/{id}", cotisation.getId())
                        .with(csrf()).with(requestDetails).header("User-Agent", "audit-test")
                        .param("datePaiement", LocalDate.now().minusDays(1).toString())
                        .param("membreId", membre.getId().toString())
                        .param("montant", "2500"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/cotisations/{id}/supprimer", cotisation.getId())
                        .with(csrf()).with(requestDetails).header("User-Agent", "audit-test"))
                .andExpect(status().is3xxRedirection());

        var journal = journalActionRepository.findAll(
                Sort.by(Sort.Direction.ASC, "dateOperation"));
        var paymentJournal = journal.stream()
                .filter(ligne -> ligne.getEntiteId().equals(cotisation.getId()))
                .toList();
        org.assertj.core.api.Assertions.assertThat(paymentJournal)
                .extracting(JournalAction::getAction)
                .containsExactlyInAnyOrder(
                        ActionJournal.CREATION, ActionJournal.MODIFICATION, ActionJournal.SUPPRESSION);
        var creation = paymentJournal.stream().filter(ligne -> ligne.getAction() == ActionJournal.CREATION)
                .findFirst().orElseThrow();
        var modification = paymentJournal.stream().filter(ligne -> ligne.getAction() == ActionJournal.MODIFICATION)
                .findFirst().orElseThrow();
        var suppression = paymentJournal.stream().filter(ligne -> ligne.getAction() == ActionJournal.SUPPRESSION)
                .findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(creation.getAncienMontant()).isNull();
        org.assertj.core.api.Assertions.assertThat(creation.getNouveauMontant())
                .isEqualByComparingTo("1000");
        org.assertj.core.api.Assertions.assertThat(modification.getAncienMontant())
                .isEqualByComparingTo("1000");
        org.assertj.core.api.Assertions.assertThat(modification.getNouveauMontant())
                .isEqualByComparingTo("2500");
        org.assertj.core.api.Assertions.assertThat(suppression.getAncienMontant())
                .isEqualByComparingTo("2500");
        org.assertj.core.api.Assertions.assertThat(suppression.getNouveauMontant()).isNull();
        org.assertj.core.api.Assertions.assertThat(suppression.getMembre()).isEqualTo("Dupont Aline");
        org.assertj.core.api.Assertions.assertThat(suppression.getUtilisateur()).isEqualTo("user");
        org.assertj.core.api.Assertions.assertThat(suppression.getAdresseIp()).isEqualTo("203.0.113.17");
        org.assertj.core.api.Assertions.assertThat(suppression.getUserAgent()).isEqualTo("audit-test");
        org.assertj.core.api.Assertions.assertThat(cotisationRepository.existsById(cotisation.getId())).isFalse();
    }
}
