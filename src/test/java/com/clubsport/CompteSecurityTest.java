package com.clubsport;

import com.clubsport.assistance.*;
import com.clubsport.comptes.*;
import com.clubsport.cotisations.*;
import com.clubsport.membres.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CompteSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private CotisationRepository cotisationRepository;

    @Autowired
    private AssistanceContributionRepository assistanceRepository;

    @Autowired
    private EvenementRepository evenementRepository;

    @Autowired
    private MembreService membreService;

    @Autowired
    private UtilisateurService utilisateurService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${club.admin.username}")
    private String adminUsername;

    @Value("${club.admin.password}")
    private String adminPassword;

    @Test
    void addingMemberCreatesBCryptAccountWithTemporaryPassword() {
        MembreForm form = new MembreForm();
        form.setNom("Dupont");
        form.setPrenom("Aline");
        form.setContact("+257 12345678");
        form.setEmail("aline@example.com");
        Membre membre = membreService.create(form);

        Utilisateur account = utilisateurRepository.findByMembre_Id(membre.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(account.getEmail()).isEqualTo("aline@example.com");
        org.assertj.core.api.Assertions.assertThat(account.getRole()).isEqualTo(RoleUtilisateur.MEMBRE);
        org.assertj.core.api.Assertions.assertThat(account.isEnabled()).isTrue();
        org.assertj.core.api.Assertions.assertThat(account.isChangementMotDePasseObligatoire()).isTrue();
        org.assertj.core.api.Assertions.assertThat(account.getPassword()).startsWith("{bcrypt}");
        org.assertj.core.api.Assertions.assertThat(passwordEncoder.matches("1234", account.getPassword())).isTrue();
    }

    @Test
    void memberMustChangeInitialPasswordBeforeOpeningMemberSpace() throws Exception {
        Membre membre = saveMember("Dupont", "Aline", "aline@example.com");
        utilisateurService.creerPourMembre(membre);

        MockHttpSession session = login("aline@example.com", "1234", "/mon-espace/mot-de-passe");
        mockMvc.perform(get("/mon-espace").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mon-espace/mot-de-passe"));
        mockMvc.perform(get("/mon-espace/mot-de-passe").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Changement obligatoire")));

        mockMvc.perform(post("/mon-espace/mot-de-passe")
                        .session(session)
                        .with(csrf())
                        .param("motDePasseActuel", "1234")
                        .param("nouveauMotDePasse", "nouveau-secret")
                        .param("confirmation", "nouveau-secret"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mon-espace"));

        mockMvc.perform(get("/mon-espace").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mon profil")));
        Utilisateur account = utilisateurRepository.findByMembre_Id(membre.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(account.isChangementMotDePasseObligatoire()).isFalse();
    }

    @Test
    void rejectsTemporaryOrTooShortPasswordAndWrongCurrentPassword() throws Exception {
        Membre membre = saveMember("Dupont", "Aline", "aline@example.com");
        utilisateurService.creerPourMembre(membre);
        MockHttpSession session = login("aline@example.com", "1234", "/mon-espace/mot-de-passe");

        mockMvc.perform(post("/mon-espace/mot-de-passe")
                        .session(session).with(csrf())
                        .param("motDePasseActuel", "1234")
                        .param("nouveauMotDePasse", "1234")
                        .param("confirmation", "1234"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("différent du mot de passe initial 1234")));

        mockMvc.perform(post("/mon-espace/mot-de-passe")
                        .session(session).with(csrf())
                        .param("motDePasseActuel", "incorrect")
                        .param("nouveauMotDePasse", "nouveau-secret")
                        .param("confirmation", "nouveau-secret"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Le mot de passe actuel est incorrect.")));
    }

    @Test
    void memberSpaceOnlyShowsTheAuthenticatedMembersData() throws Exception {
        Membre member = saveMember("Dupont", "Aline", "aline@example.com");
        Membre other = saveMember("Martin", "Paul", "paul@example.com");
        Evenement beneficiaryEvent = evenementRepository.saveAndFlush(new Evenement(
                member, TypeEvenement.MALADIE, LocalDate.now()));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.now(), member, new BigDecimal("1111")));
        cotisationRepository.saveAndFlush(new Cotisation(
                LocalDate.now(), other, new BigDecimal("2222")));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                beneficiaryEvent, other, new BigDecimal("3333"), LocalDate.now()));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                evenementRepository.saveAndFlush(new Evenement(
                        other, TypeEvenement.DEUIL, LocalDate.now())),
                member, new BigDecimal("4444"), LocalDate.now()));
        Utilisateur account = utilisateurService.creerPourMembre(member);
        utilisateurService.changerMotDePasse(account, "mot-de-passe-aline");

        MockHttpSession session = login("aline@example.com", "mot-de-passe-aline", "/mon-espace");
        String page = mockMvc.perform(get("/mon-espace").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aline Dupont")))
                .andExpect(content().string(containsString("1.111 FBu")))
                .andExpect(content().string(containsString("3.333 FBu")))
                .andExpect(content().string(containsString("4.444 FBu")))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(page).doesNotContain("Paul Martin").doesNotContain("2.222 FBu");
    }

    @Test
    void changingEmailRequiresCurrentPasswordAndUpdatesLoginIdentity() throws Exception {
        Membre membre = saveMember("Dupont", "Aline", "aline@example.com");
        Utilisateur account = utilisateurService.creerPourMembre(membre);
        utilisateurService.changerMotDePasse(account, "mot-de-passe");
        MockHttpSession session = login("aline@example.com", "mot-de-passe", "/mon-espace");

        mockMvc.perform(post("/mon-espace/profil")
                        .session(session).with(csrf())
                        .param("nom", "Dupont").param("prenom", "Aline")
                        .param("contact", "+257 12345678").param("email", "nouveau@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("requis pour changer l’adresse e-mail")));

        mockMvc.perform(post("/mon-espace/profil")
                        .session(session).with(csrf())
                        .param("nom", "Dupont").param("prenom", "Aline")
                        .param("contact", "+257 12345678").param("email", "nouveau@example.com")
                        .param("motDePasseActuel", "mot-de-passe"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mon-espace"));

        org.assertj.core.api.Assertions.assertThat(
                utilisateurRepository.findByEmailIgnoreCase("nouveau@example.com")).isPresent();
        org.assertj.core.api.Assertions.assertThat(
                membreRepository.findByEmailIgnoreCase("nouveau@example.com")).isPresent();
        mockMvc.perform(get("/mon-espace").session(session)).andExpect(status().isOk());
    }

    @Test
    void fiveBadLoginsTemporarilyLockMemberAccount() throws Exception {
        Membre membre = saveMember("Dupont", "Aline", "aline@example.com");
        utilisateurService.creerPourMembre(membre);

        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/login").with(csrf())
                            .param("username", "aline@example.com")
                            .param("password", "incorrect"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error"));
        }

        Utilisateur account = utilisateurRepository.findByMembre_Id(membre.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(account.isAccountNonLocked()).isFalse();
        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "aline@example.com")
                        .param("password", "1234"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void adminCanResetMemberPasswordToTemporaryCredential() throws Exception {
        Membre membre = saveMember("Dupont", "Aline", "aline@example.com");
        Utilisateur account = utilisateurService.creerPourMembre(membre);
        utilisateurService.changerMotDePasse(account, "ancien-secret");

        mockMvc.perform(post("/membres/{id}/reinitialiser-mot-de-passe", membre.getId())
                        .with(csrf()).with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user(adminUsername).roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/membres"));

        account = utilisateurRepository.findByMembre_Id(membre.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(account.isChangementMotDePasseObligatoire()).isTrue();
        org.assertj.core.api.Assertions.assertThat(passwordEncoder.matches("1234", account.getPassword())).isTrue();
    }

    @Test
    @WithMockUser(roles = "MEMBRE")
    void memberGetsForbiddenForAdminPagesAndActions() throws Exception {
        for (String path : new String[]{
                "/", "/menu", "/membres", "/membres/1/modifier", "/cotisations",
                "/cotisations/1/modifier", "/parametres", "/rapports", "/rapports/date",
                "/rapports/mensuel", "/rapports/date/pdf?date=" + LocalDate.now(),
                "/rapports/mensuel/pdf?mois=1&annee=2026",
                "/rapports/date/excel?date=" + LocalDate.now(),
                "/rapports/mensuel/excel?mois=1&annee=2026", "/assistance",
                "/assistance/evenements", "/assistance/clotures", "/assistance/clotures/1"}) {
            mockMvc.perform(get(path)).andExpect(status().isForbidden());
        }

        for (String path : new String[]{
                "/membres", "/membres/1", "/membres/1/supprimer",
                "/membres/1/reinitialiser-mot-de-passe", "/cotisations", "/cotisations/1",
                "/cotisations/1/supprimer", "/parametres", "/assistance",
                "/assistance/evenements", "/assistance/evenements/1/cloturer"}) {
            mockMvc.perform(post(path).with(csrf())).andExpect(status().isForbidden());
        }
    }

    @Test
    void configuredAdminStillAuthenticatesAndRedirectsToDashboard() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("username", adminUsername)
                        .param("password", adminPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    private Membre saveMember(String nom, String prenom, String email) {
        return membreRepository.saveAndFlush(new Membre(nom, prenom, "+257 12345678", email));
    }

    private MockHttpSession login(String username, String password, String destination) throws Exception {
        var result = mockMvc.perform(post("/login").with(csrf())
                        .param("username", username)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(destination))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
