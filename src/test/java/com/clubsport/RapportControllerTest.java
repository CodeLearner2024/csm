package com.clubsport;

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
                .andExpect(content().string(containsString("name=\"annee\"")));

        mockMvc.perform(get("/rapports/date"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rapport par date")))
                .andExpect(content().string(containsString("name=\"date\"")));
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
                .andExpect(content().string(containsString("Total général")))
                .andExpect(content().string(containsString("350 FBu")))
                .andExpect(content().string(containsString("Nombre de cotisants : 2")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("11111111"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("aline@example.com"))))
                .andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(countOccurrences(html, "Dupont Aline")).isEqualTo(2);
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
                .andExpect(content().string(containsString("Ndaye Eric")))
                .andExpect(content().string(containsString(">12.500</td>")))
                .andExpect(content().string(containsString("12.500 FBu")))
                .andExpect(content().string(containsString("Nombre de cotisants : 1")));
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
                .andExpect(content().string(containsString("Aucune cotisation n’a été enregistrée pour ce mois.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Total général"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void emptyDateShowsEmptyMessage() throws Exception {
        mockMvc.perform(get("/rapports/date").param("date", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune cotisation n’a été enregistrée à cette date.")));
    }

    private int countOccurrences(String content, String text) {
        return (content.length() - content.replace(text, "").length()) / text.length();
    }
}
