package com.clubsport;

import com.clubsport.tracabilite.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TracabiliteControllerTest {

    private static final String SUPER_ADMIN_TEST_PASSWORD = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void superAdminPassword(DynamicPropertyRegistry registry) {
        registry.add("SADMIN_PASSWORD", () -> SUPER_ADMIN_TEST_PASSWORD);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JournalActionRepository journalActionRepository;

    @Value("${SADMIN_PASSWORD}")
    private String superAdminPassword;

    @Test
    void configuredSuperAdminLoginGetsAdminAndAuditPermissions() throws Exception {
        var result = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "sadmin")
                        .param("password", superAdminPassword))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        mockMvc.perform(get("/tracabilite").session(
                        (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Journal des opérations")));
        mockMvc.perform(get("/membres").session(
                        (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN"})
    void regularAdminCannotAccessAuditPage() throws Exception {
        mockMvc.perform(get("/tracabilite")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_MEMBRE"})
    void memberCannotAccessAuditPage() throws Exception {
        mockMvc.perform(get("/tracabilite")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "ROLE_SUPER_ADMIN"})
    void superAdminCanFilterAndPageThroughAuditEntries() throws Exception {
        ContexteJournal context = new ContexteJournal("audituser@example.com", "127.0.0.1", "test-agent");
        LocalDate auditDate = LocalDate.now(ZoneId.of("Africa/Bujumbura"));
        for (int index = 0; index < 11; index++) {
            journalActionRepository.saveAndFlush(new JournalAction(
                    EntiteJournal.COTISATION,
                    (long) index + 1,
                    ActionJournal.CREATION,
                    context,
                    "Dupont Aline",
                    null,
                    new BigDecimal("1000")));
        }

        mockMvc.perform(get("/tracabilite")
                        .param("entite", "COTISATION")
                        .param("action", "CREATION")
                        .param("utilisateur", "audituser")
                        .param("dateDebut", auditDate.toString())
                        .param("dateFin", auditDate.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Journal des opérations")))
                .andExpect(content().string(containsString("Page 1 sur 2")))
                .andExpect(content().string(containsString("Dupont Aline")))
                .andExpect(content().string(containsString("audituser@example.com")));

        mockMvc.perform(get("/tracabilite")
                        .param("entite", "COTISATION")
                        .param("action", "CREATION")
                        .param("utilisateur", "audituser")
                        .param("dateDebut", auditDate.toString())
                        .param("dateFin", auditDate.toString())
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 2 sur 2")));

        mockMvc.perform(get("/tracabilite").param("utilisateur", "absent"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune opération ne correspond aux filtres.")));
    }
}
