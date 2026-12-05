package com.habitat.server;

import com.habitat.server.dto.AuthResponse;
import com.habitat.server.dto.LoginRequest;
import com.habitat.server.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String register(String email, String password) throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(email, password))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(response, AuthResponse.class).token();
    }

    @Test
    void register_validRequest_returnsUsableToken() throws Exception {
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("new.user@example.com", "correct-password"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("new.user@example.com"))
            .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void register_duplicateEmail_returns400() throws Exception {
        register("dupe@example.com", "correct-password");

        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("dupe@example.com", "another-password"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void register_emailIsCaseInsensitive_treatedAsDuplicate() throws Exception {
        register("case.test@example.com", "correct-password");

        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("Case.Test@Example.com", "another-password"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void register_blankEmail_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("", "correct-password"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void register_tooShortPassword_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest("short.pw@example.com", "short"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void login_correctCredentials_returnsUsableToken() throws Exception {
        register("login.success@example.com", "correct-password");

        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("login.success@example.com", "correct-password"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("login.success@example.com"))
            .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        register("login.wrongpw@example.com", "correct-password");

        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("login.wrongpw@example.com", "wrong-password"))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void login_unknownEmail_returns401() throws Exception {
        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("nobody@example.com", "correct-password"))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/habits"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withGarbageToken_returns401() throws Exception {
        mockMvc.perform(get("/habits").header("Authorization", "Bearer not-a-real-token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withRegisteredUsersToken_returns200() throws Exception {
        String token = register("full.flow@example.com", "correct-password");

        mockMvc.perform(get("/habits").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    @Test
    void healthAndAuthEndpoints_areReachableWithoutAToken() throws Exception {
        mockMvc.perform(get("/health")).andExpect(status().isOk());
    }
}
