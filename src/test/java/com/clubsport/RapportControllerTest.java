package com.clubsport;

import com.clubsport.assistance.*;
import com.clubsport.cotisations.*;
import com.clubsport.membres.Membre;
import com.clubsport.membres.MembreRepository;
import com.clubsport.parametres.*;
import com.clubsport.rapports.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RapportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private CotisationRepository cotisationRepository;

    @Autowired
    private AssistanceContributionRepository assistanceRepository;

    @Autowired
    private EvenementRepository evenementRepository;

    @Test
    void anonymousReportRoutesRedirectToLogin() throws Exception {
        mockMvc.perform(get("/rapports"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/login")));
        mockMvc.perform(get("/rapports/mensuel"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/login")));
        mockMvc.perform(get("/rapports/date"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/login")));
        mockMvc.perform(get("/rapports/mensuel/pdf").param("mois", "12").param("annee", "2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/login")));
        mockMvc.perform(get("/rapports/date/pdf").param("date", "2026-12-22"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/login")));
        mockMvc.perform(get("/rapports/mensuel/excel").param("mois", "12").param("annee", "2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/login")));
        mockMvc.perform(get("/rapports/date/excel").param("date", "2026-12-22"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/login")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void reportMenuAndMonthlyReportAreAvailable() throws Exception {
        mockMvc.perform(get("/rapports"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rapport mensuel")))
                .andExpect(content().string(containsString("Rapport par date")))
                .andExpect(content().string(containsString("href=\"/rapports/date\"")));

        mockMvc.perform(get("/rapports/mensuel"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rapport mensuel")))
                .andExpect(content().string(containsString("name=\"mois\"")))
                .andExpect(content().string(containsString("name=\"annee\"")))
                .andExpect(content().string(containsString("Télécharger Excel")));

        mockMvc.perform(get("/rapports/date"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rapport par date")))
                .andExpect(content().string(containsString("name=\"date\"")))
                .andExpect(content().string(containsString("Télécharger Excel")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void monthlyReportPagesMemberRowsWithoutChangingFullPeriodTotals() throws Exception {
        for (int index = 0; index < 11; index++) {
            Membre membre = membreRepository.saveAndFlush(new Membre(
                    "Rapport", String.format("%02d", index),
                    "1234567" + index, "report" + index + "@example.com"));
            cotisationRepository.saveAndFlush(new Cotisation(
                    LocalDate.of(2026, 12, 22), membre, new BigDecimal("1000")));
        }

        mockMvc.perform(get("/rapports/mensuel").param("mois", "12").param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("09</td>")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("10</td>"))))
                .andExpect(content().string(containsString("Page 1 sur 2")))
                .andExpect(content().string(containsString("11.000")))
                .andExpect(content().string(containsString("/rapports/mensuel?mois=12&amp;annee=2026&amp;page=1")));

        mockMvc.perform(get("/rapports/mensuel")
                        .param("mois", "12").param("annee", "2026").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("10</td>")))
                .andExpect(content().string(containsString("Page 2 sur 2")))
                .andExpect(content().string(containsString("11.000")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void monthlyReportGroupsByMemberAndIncludesBothMonthBoundaries() throws Exception {
        Membre memberOne = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "11111111", "aline@example.com"));
        Membre memberTwo = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "22222222", "aline2@example.com"));

        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 3, 1), memberOne, new BigDecimal("100")));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 3, 15), memberOne, new BigDecimal("200")));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 3, 31), memberTwo, new BigDecimal("50")));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 4, 1), memberOne, new BigDecimal("900")));

        String html = mockMvc.perform(get("/rapports/mensuel")
                        .param("mois", "3")
                        .param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Totaux")))
                .andExpect(content().string(containsString(">350</td>")))
                .andExpect(content().string(containsString("Cotisations (FBu)")))
                .andExpect(content().string(containsString("Assistances (FBu)")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("11111111"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("aline@example.com"))))
                .andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(countOccurrences(html, ">Dupont</td>")).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(html.indexOf(">300</td>"))
                .isLessThan(html.indexOf(">50</td>"));
        org.assertj.core.api.Assertions.assertThat(html).doesNotContain(">900</td>");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void decemberReportIncludesPaymentOnDecemberTwentySecond() throws Exception {
        Membre member = membreRepository.saveAndFlush(
                new Membre("Ndaye", "Eric", "11111111", "eric@example.com"));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 12, 22), member, new BigDecimal("12500")));

        mockMvc.perform(get("/rapports/mensuel")
                        .param("mois", "12")
                        .param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Décembre 2026")))
                .andExpect(content().string(containsString(">Ndaye</td>")))
                .andExpect(content().string(containsString(">Eric</td>")))
                .andExpect(content().string(containsString(">12.500</td>")))
                .andExpect(content().string(containsString(">0</td>")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void dateReportShowsOnlyPaymentsFromSelectedDate() throws Exception {
        Membre member = membreRepository.saveAndFlush(
                new Membre("Ndaye", "Eric", "11111111", "eric@example.com"));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 12, 22), member, new BigDecimal("1000")));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 12, 23), member, new BigDecimal("9000")));

        mockMvc.perform(get("/rapports/date")
                        .param("date", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Résultats du 22/12/2026")))
                .andExpect(content().string(containsString(">1.000</td>")))
                .andExpect(content().string(containsString("1.000 FBu")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("9.000"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void monthlyReportIncludesAssistanceOnlyAndCombinesAmountsForSameMember() throws Exception {
        Membre beneficiary = membreRepository.saveAndFlush(
                new Membre("Benef", "Alice", "11111111", "benef@example.com"));
        Membre assistanceOnly = membreRepository.saveAndFlush(
                new Membre("Ndaye", "Eric", "22222222", "eric@example.com"));
        Membre both = membreRepository.saveAndFlush(
                new Membre("Ndaye", "Jean", "33333333", "jean@example.com"));
        Evenement assistanceOnlyEvent = evenementRepository.saveAndFlush(
                new Evenement(beneficiary, TypeEvenement.MALADIE, LocalDate.of(2026, 1, 2)));
        Evenement bothEvent = evenementRepository.saveAndFlush(
                new Evenement(beneficiary, TypeEvenement.DEUIL, LocalDate.of(2026, 1, 3)));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                assistanceOnlyEvent, assistanceOnly, new BigDecimal("8000"), LocalDate.of(2026, 3, 10)));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                bothEvent, both, new BigDecimal("7000"), LocalDate.of(2026, 3, 11)));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 3, 12), both, new BigDecimal("5000")));

        String html = mockMvc.perform(get("/rapports/mensuel")
                        .param("mois", "3")
                        .param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ndaye")))
                .andExpect(content().string(containsString(">8.000</td>")))
                .andExpect(content().string(containsString(">7.000</td>")))
                .andExpect(content().string(containsString(">5.000</td>")))
                .andExpect(content().string(containsString(">12.000</td>")))
                .andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(html).contains(">0</td>");
        org.assertj.core.api.Assertions.assertThat(html).doesNotContain("benef@example.com");
        org.assertj.core.api.Assertions.assertThat(countOccurrences(html, ">Ndaye</td>")).isEqualTo(2);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void dailyReportIncludesClosedEventPaymentByContributionDate() throws Exception {
        Membre beneficiary = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "11111111", "aline@example.com"));
        Membre contributor = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "22222222", "paul@example.com"));
        Evenement event = evenementRepository.saveAndFlush(
                new Evenement(beneficiary, TypeEvenement.MALADIE, LocalDate.of(2026, 1, 5)));
        event.cloturer();
        evenementRepository.saveAndFlush(event);
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                event, contributor, new BigDecimal("15000"), LocalDate.of(2026, 12, 22)));

        mockMvc.perform(get("/rapports/date").param("date", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Martin")))
                .andExpect(content().string(containsString("Assistance")))
                .andExpect(content().string(containsString("Maladie — Dupont Aline")))
                .andExpect(content().string(containsString("15.000 FBu")))
                .andExpect(content().string(containsString("Total des assistances")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void monthlyAndDailyExcelExportsHaveRequestedColumnsAndTotals() throws Exception {
        Membre beneficiary = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "11111111", "aline@example.com"));
        Membre contributor = membreRepository.saveAndFlush(
                new Membre("Martin", "Paul", "22222222", "paul@example.com"));
        Evenement event = evenementRepository.saveAndFlush(
                new Evenement(beneficiary, TypeEvenement.MARIAGE, LocalDate.of(2026, 1, 1)));
        event.cloturer();
        evenementRepository.saveAndFlush(event);
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 12, 22), contributor, new BigDecimal("5000")));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                event, contributor, new BigDecimal("7000"), LocalDate.of(2026, 12, 22)));

        byte[] monthly = mockMvc.perform(get("/rapports/mensuel/excel")
                        .param("mois", "12").param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse().getContentAsByteArray();
        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(monthly))) {
            var sheet = workbook.getSheetAt(0);
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(0).getStringCellValue())
                    .isEqualTo("Nom");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(2).getStringCellValue())
                    .isEqualTo("Cotisations");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(3).getStringCellValue())
                    .isEqualTo("Assistances");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(2).getNumericCellValue())
                    .isEqualTo(5000);
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(3).getNumericCellValue())
                    .isEqualTo(7000);
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(4).getNumericCellValue())
                    .isEqualTo(12000);
        }

        byte[] daily = mockMvc.perform(get("/rapports/date/excel").param("date", "2026-12-22"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(daily))) {
            var sheet = workbook.getSheetAt(0);
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(2).getStringCellValue())
                    .isEqualTo("Type");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(0).getCell(3).getStringCellValue())
                    .isEqualTo("Événement");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(2).getStringCellValue())
                    .isEqualTo("Assistance");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(1).getCell(3).getStringCellValue())
                    .isEqualTo("Mariage — Dupont Aline");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(2).getCell(2).getStringCellValue())
                    .isEqualTo("Cotisation");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(5).getCell(0).getStringCellValue())
                    .isEqualTo("Total général");
            org.assertj.core.api.Assertions.assertThat(sheet.getRow(5).getCell(4).getNumericCellValue())
                    .isEqualTo(12000);
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void monthlyAndDateReportsCanBeDownloadedAsPdf() throws Exception {
        Membre member = membreRepository.saveAndFlush(
                new Membre("Ndaye", "Eric", "11111111", "eric@example.com"));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.of(2026, 12, 22), member, new BigDecimal("12500")));

        byte[] monthlyPdf = mockMvc.perform(get("/rapports/mensuel/pdf")
                        .param("mois", "12")
                        .param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string(
                        "Content-Disposition",
                        containsString("Rapport-mensuel-decembre-2026.pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        org.assertj.core.api.Assertions.assertThat(monthlyPdf).startsWith(new byte[]{37, 80, 68, 70});

        byte[] datePdf = mockMvc.perform(get("/rapports/date/pdf").param("date", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString("rapport-date-2026-12-22.pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        org.assertj.core.api.Assertions.assertThat(datePdf).startsWith(new byte[]{37, 80, 68, 70});
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void emptyMonthShowsEmptyMessage() throws Exception {
        mockMvc.perform(get("/rapports/mensuel")
                        .param("mois", "2")
                        .param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun paiement n’a été enregistré pour ce mois.")))
                .andExpect(content().string(containsString("Totaux")))
                .andExpect(content().string(containsString(">0</td>")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void emptyDateShowsEmptyMessage() throws Exception {
        mockMvc.perform(get("/rapports/date").param("date", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun paiement n’a été enregistré à cette date.")));
    }

    private int countOccurrences(String content, String text) {
        return (content.length() - content.replace(text, "").length()) / text.length();
    }
}
