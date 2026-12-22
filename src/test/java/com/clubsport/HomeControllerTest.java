package com.clubsport;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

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

    @Test
    void loginPageIsAvailableWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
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
                .andExpect(content().string(containsString("href=\"/menu\">Continuer</a>")));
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
                .andExpect(content().string(containsString("/css/app.css")));
        mockMvc.perform(get("/css/app.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".btn-primary")));
    }
}
