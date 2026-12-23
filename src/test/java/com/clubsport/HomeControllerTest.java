package com.clubsport;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private EvenementRepository evenementRepository;

    @Autowired
    private AssistanceContributionRepository assistanceRepository;

    @Test
    void loginPageIsAvailableWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("<title>Connexion | Sport-Club</title>")))
                .andExpect(content().string(containsString(">Sport-Club</span>")))
                .andExpect(content().string(containsString(">S</span>")))
                .andExpect(content().string(containsString("<h1>Connexion</h1>")))
                .andExpect(content().string(containsString("Adresse e-mail ou nom d'utilisateur")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Créer un compte"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Bon retour"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("Connectez-vous pour accéder à la gestion de votre club."))));
    }

    @Test
    void anonymousHomePageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void authenticatedHomePageReturnsOk() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<h1>Tableau de bord</h1>")))
                .andExpect(content().string(containsString("class=\"is-active\"")))
                .andExpect(content().string(containsString("Rechercher un membre")))
                .andExpect(content().string(containsString("Montant total cotisé")))
                .andExpect(content().string(containsString("Montant en dette")))
                .andExpect(content().string(containsString("Assistances en cours")))
                .andExpect(content().string(containsString("0 événements non clôturés")))
                .andExpect(content().string(containsString("Cotisations par mois")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("const monthlyLabels = [")))
                .andExpect(content().string(containsString("const monthlyValues = [")))
                .andExpect(content().string(containsString("pointRadius: 5")))
                .andExpect(content().string(containsString("label: \"Total cotisé (FBu)\"")))
                .andExpect(content().string(containsString("chart-title-indicator")))
                .andExpect(content().string(containsString(">user</span>")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Continuer"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @Transactional
    void dashboardShowsZeroAssistanceWhenThereAreNoEvents() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Assistances en cours")))
                .andExpect(content().string(containsString(">0</span>")))
                .andExpect(content().string(containsString("0 événements non clôturés")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @Transactional
    void dashboardSumsEveryPaymentForOpenEventsAndCountsEvents() throws Exception {
        Membre beneficiaryOne = saveMember("Benef", "Un", "benef1@example.com");
        Membre beneficiaryTwo = saveMember("Benef", "Deux", "benef2@example.com");
        Membre contributorOne = saveMember("Membre", "Un", "member1@example.com");
        Membre contributorTwo = saveMember("Membre", "Deux", "member2@example.com");
        Evenement first = evenementRepository.saveAndFlush(new Evenement(
                beneficiaryOne, TypeEvenement.MALADIE, LocalDate.now().minusMonths(2)));
        Evenement second = evenementRepository.saveAndFlush(new Evenement(
                beneficiaryTwo, TypeEvenement.DEUIL, LocalDate.now().plusDays(1)));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                first, contributorOne, new BigDecimal("2500"), LocalDate.now().minusYears(1)));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                first, contributorTwo, new BigDecimal("4000"), LocalDate.now()));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">6.500</span>")))
                .andExpect(content().string(containsString("2 événements non clôturés")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @Transactional
    void dashboardExcludesPaymentsFromClosedEvents() throws Exception {
        Membre beneficiaryOpen = saveMember("Benef", "Ouvert", "benef-open@example.com");
        Membre beneficiaryClosed = saveMember("Benef", "Cloture", "benef-closed@example.com");
        Membre contributor = saveMember("Membre", "Payeur", "payer@example.com");
        Evenement open = evenementRepository.saveAndFlush(new Evenement(
                beneficiaryOpen, TypeEvenement.MARIAGE, LocalDate.now().minusMonths(1)));
        Evenement closed = evenementRepository.saveAndFlush(new Evenement(
                beneficiaryClosed, TypeEvenement.NAISSANCE, LocalDate.now().minusMonths(3)));
        closed.cloturer();
        evenementRepository.saveAndFlush(closed);
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                open, contributor, new BigDecimal("3000"), LocalDate.now().minusMonths(1)));
        assistanceRepository.saveAndFlush(new AssistanceContribution(
                closed, contributor, new BigDecimal("9000"), LocalDate.now().minusMonths(3)));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">3.000</span>")))
                .andExpect(content().string(containsString("1 événement non clôturé")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(">12.000</span>"))));
    }

    private Membre saveMember(String nom, String prenom, String email) {
        return membreRepository.saveAndFlush(new Membre(nom, prenom, "12345678", email));
    }

    @Test
    void anonymousMembersPageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/membres"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void authenticatedMembersPageReturnsOk() throws Exception {
        mockMvc.perform(get("/membres"))
                .andExpect(status().isOk())
                .andExpect(view().name("membres"));
    }

    @Test
    void anonymousMenuPageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/menu"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void authenticatedMenuPageReturnsOkWithModuleLinks() throws Exception {
        mockMvc.perform(get("/menu"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/membres\"")))
                .andExpect(content().string(containsString("href=\"/cotisations\"")))
                .andExpect(content().string(containsString("href=\"/parametres\"")))
                .andExpect(content().string(containsString("href=\"/rapports\"")));
    }

    @Test
    void anonymousContributionsPageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/cotisations"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void authenticatedContributionsPageReturnsOk() throws Exception {
        mockMvc.perform(get("/cotisations"))
                .andExpect(status().isOk())
                .andExpect(view().name("cotisations"));
    }

    @Test
    void anonymousSettingsPageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/parametres"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void authenticatedSettingsPageReturnsOk() throws Exception {
        mockMvc.perform(get("/parametres"))
                .andExpect(status().isOk())
                .andExpect(view().name("parametres"));
    }

    @Test
    void loginPageLoadsApplicationStylesheet() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/css/app.css")))
                .andExpect(content().string(containsString("/images/login.jpg")))
                .andExpect(content().string(containsString("alt=\"Photo du club sportif\"")))
                .andExpect(content().string(containsString("name=\"username\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Tableau de bord"))));
        mockMvc.perform(get("/css/app.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".btn-primary")))
                .andExpect(content().string(containsString("object-fit: cover")))
                .andExpect(content().string(containsString("@media (max-width: 767px)")));
    }

    @Test
    void loginImageIsAvailableWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/images/login.jpg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(new ClassPathResource("static/images/image.jpg").getContentAsByteArray()));
    }
}
