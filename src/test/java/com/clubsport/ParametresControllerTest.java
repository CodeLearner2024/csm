package com.clubsport;

import com.clubsport.parametres.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
class ParametresControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ParametreCotisationRepository repository;

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsAndUpdatesSingleCycleParameter() throws Exception {
        mockMvc.perform(get("/parametres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun paramètre n’est enregistré.")));

        mockMvc.perform(post("/parametres")
                        .with(csrf())
                        .param("nomClub", "Club Sportif Aigle")
                        .param("dateDebutCycle", "2026-01-01")
                        .param("montant", "25000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/parametres"))
                .andExpect(flash().attribute("success", "Les paramètres ont été enregistrés avec succès."));

        mockMvc.perform(post("/parametres")
                        .with(csrf())
                        .param("nomClub", "Club Sportif Aigle")
                        .param("dateDebutCycle", "2026-07-01")
                        .param("montant", "30000"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/parametres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Un paramètre de cotisation est déjà enregistré.")))
                .andExpect(content().string(containsString("value=\"Club Sportif Aigle\"")))
                .andExpect(content().string(containsString("value=\"2026-07-01\"")))
                .andExpect(content().string(containsString("value=\"30000")));

        org.assertj.core.api.Assertions.assertThat(repository.count()).isEqualTo(1);
        ParametreCotisation saved = repository.findAll().get(0);
        org.assertj.core.api.Assertions.assertThat(saved.getNomClub()).isEqualTo("Club Sportif Aigle");
        org.assertj.core.api.Assertions.assertThat(saved.getDateDebutCycle().toString()).isEqualTo("2026-07-01");
        org.assertj.core.api.Assertions.assertThat(saved.getMontant()).isEqualByComparingTo("30000");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsMissingDateAndNonPositiveAmount() throws Exception {
        mockMvc.perform(post("/parametres")
                        .with(csrf())
                        .param("nomClub", "")
                        .param("dateDebutCycle", "")
                        .param("montant", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La date de début du cycle est obligatoire.")))
                .andExpect(content().string(containsString("Le nom du club est obligatoire.")))
                .andExpect(content().string(containsString("Le montant doit être supérieur à 0.")));

        org.assertj.core.api.Assertions.assertThat(repository.count()).isZero();
    }
}
