package com.clubsport;

import com.clubsport.comptes.*;
import com.clubsport.cotisations.*;
import com.clubsport.membres.*;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MembreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private CotisationRepository cotisationRepository;

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsMemberAndShowsSuccessMessage() throws Exception {
        mockMvc.perform(post("/membres")
                        .with(csrf())
                        .param("nom", "Dupont")
                        .param("prenom", "Aline")
                        .param("contact", "+257 12345678")
                        .param("email", "aline@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/membres"))
                .andExpect(flash().attribute("success", "Le membre a été ajouté avec succès."));

        mockMvc.perform(get("/membres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("aline@example.com")))
                .andExpect(content().string(containsString("Dupont")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void successMessageRendersAsToastNotification() throws Exception {
        mockMvc.perform(get("/membres")
                        .flashAttr("success", "Le membre a été modifié avec succès."))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"toast-notification\"")))
                .andExpect(content().string(containsString("role=\"status\"")))
                .andExpect(content().string(containsString("Le membre a été modifié avec succès.")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidFieldsReopenDialogAndPreserveSubmittedValues() throws Exception {
        mockMvc.perform(post("/membres")
                        .with(csrf())
                        .param("nom", "D")
                        .param("prenom", "")
                        .param("contact", "12 34")
                        .param("email", "adresse-invalide"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString("Le nom doit contenir entre 2 et 50 caractères.")))
                .andExpect(content().string(containsString("Le prénom est obligatoire.")))
                .andExpect(content().string(containsString("Le contact doit contenir de 8 à 15 chiffres")))
                .andExpect(content().string(containsString("Veuillez saisir une adresse e-mail valide.")))
                .andExpect(content().string(containsString("value=\"adresse-invalide\"")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void duplicateEmailIsRejected() throws Exception {
        membreRepository.saveAndFlush(new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        mockMvc.perform(post("/membres")
                        .with(csrf())
                        .param("nom", "Martin")
                        .param("prenom", "Alice")
                        .param("contact", "87654321")
                        .param("email", "ALINE@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cette adresse e-mail est déjà utilisée.")))
                .andExpect(content().string(containsString("value=\"ALINE@example.com\"")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listShowsEmptyMessageAndMemberRows() throws Exception {
        mockMvc.perform(get("/membres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun membre pour le moment.")));

        membreRepository.saveAndFlush(new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        mockMvc.perform(get("/membres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<th scope=\"col\">Nom</th>")))
                .andExpect(content().string(containsString("Dupont")))
                .andExpect(content().string(containsString("Aline")))
                .andExpect(content().string(containsString("12345678")))
                .andExpect(content().string(containsString("aline@example.com")))
                .andExpect(content().string(containsString("/modifier")))
                .andExpect(content().string(containsString("/supprimer")))
                .andExpect(content().string(containsString("id=\"delete-confirm-dialog\"")))
                .andExpect(content().string(containsString("Confirmer la suppression de ce membre ?")))
                .andExpect(content().string(containsString("Action")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void filtersMembersByNameOrFirstName() throws Exception {
        membreRepository.saveAndFlush(new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        membreRepository.saveAndFlush(new Membre("Martin", "Paul", "87654321", "paul@example.com"));

        mockMvc.perform(get("/membres").param("q", "ali"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dupont")))
                .andExpect(content().string(containsString("Aline")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("paul@example.com"))))
                .andExpect(content().string(containsString("value=\"ali\"")));

        mockMvc.perform(get("/membres").param("q", "mart"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Martin")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("aline@example.com"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void editDialogLoadsMemberAndSavesChanges() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        mockMvc.perform(get("/membres/{id}/modifier", membre.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Modifier le membre")))
                .andExpect(content().string(containsString("value=\"Dupont\"")))
                .andExpect(content().string(containsString("value=\"aline@example.com\"")))
                .andExpect(content().string(containsString("data-open=\"true\"")));

        mockMvc.perform(post("/membres/{id}", membre.getId())
                        .with(csrf())
                        .param("nom", "Martin")
                        .param("prenom", "Alice")
                        .param("contact", "87654321")
                        .param("email", "alice@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/membres"))
                .andExpect(flash().attribute("success", "Le membre a été modifié avec succès."));

        mockMvc.perform(get("/membres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Martin")))
                .andExpect(content().string(containsString("alice@example.com")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("aline@example.com"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteRemovesMember() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        mockMvc.perform(post("/membres/{id}/supprimer", membre.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/membres"))
                .andExpect(flash().attribute("success", "Le membre a été supprimé avec succès."));

        mockMvc.perform(get("/membres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun membre pour le moment.")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void memberWithContributionsCannotBeDeleted() throws Exception {
        Membre membre = membreRepository.saveAndFlush(
                new Membre("Dupont", "Aline", "12345678", "aline@example.com"));
        cotisationRepository.saveAndFlush(new Cotisation(
                java.time.LocalDate.now(), membre, new java.math.BigDecimal("1000")));

        mockMvc.perform(post("/membres/{id}/supprimer", membre.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/membres"))
                .andExpect(flash().attribute(
                        "error",
                        "Ce membre ne peut pas être supprimé, car des cotisations lui sont associées."));

        org.assertj.core.api.Assertions.assertThat(membreRepository.existsById(membre.getId())).isTrue();
        mockMvc.perform(get("/membres").flashAttr(
                        "error",
                        "Ce membre ne peut pas être supprimé, car des cotisations lui sont associées."))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ce membre ne peut pas être supprimé")))
                .andExpect(content().string(containsString("aline@example.com")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void dashboardShowsActualMemberCount() throws Exception {
        membreRepository.saveAndFlush(new Membre("Dupont", "Aline", "12345678", "aline@example.com"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">1</p>")));
    }
}
