package com.clubsport;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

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
}
