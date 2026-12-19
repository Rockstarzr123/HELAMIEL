package com.helamiel.helamiel.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "HELAMIEL_ADMIN_USER=integration-admin",
        "HELAMIEL_ADMIN_PASSWORD=IntegrationPass123"
})
@AutoConfigureMockMvc
class AdminAuthorizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedRequestToAdminPageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/productos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));

        mockMvc.perform(get("/panel"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    void publicShowcaseCanBeViewedWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/vitrina"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vitrina pública")));
    }

    @Test
    void provisionedAdministratorCanLoginAndAccessProducts() throws Exception {
        MockHttpSession session = login("integration-admin", "IntegrationPass123");

        mockMvc.perform(get("/productos").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestión de Productos")));

        mockMvc.perform(get("/panel").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pulso del obrador")));
    }

    @Test
    void publiclyRegisteredUserCannotAccessAdminPages() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"usuario\":\"regular-user\",\"password\":\"RegularPass123\"}"))
                .andExpect(status().isCreated());

        MockHttpSession session = login("regular-user", "RegularPass123");

        mockMvc.perform(get("/productos").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/panel").session(session))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession login(String usuario, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("usuario", usuario)
                        .param("password", password))
                .andReturn();

        if (result.getResolvedException() != null) {
            throw new AssertionError("Login request raised an exception", result.getResolvedException());
        }
        status().is3xxRedirection().match(result);
        redirectedUrl("/productos").match(result);
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
