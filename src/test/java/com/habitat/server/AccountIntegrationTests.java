package com.habitat.server;

import com.habitat.server.dto.AuthResponse;
import com.habitat.server.dto.LoginRequest;
import com.habitat.server.dto.RegisterRequest;
import com.habitat.server.repository.FeedbackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountIntegrationTests {
    private static final String PASSWORD = "correct-password";
    private static final String SETTINGS = """
        {"name":" Sam ","dailyTarget":4,"morningReminder":"06:30 AM","eveningCheckIn":"08:00 PM",
         "notificationsEnabled":false,"soundEffects":true,"weeklyReport":false,"themeVariant":"navy"}""";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private FeedbackRepository feedbackRepository;

    private String register(String email) throws Exception {
        String body = mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(email, PASSWORD))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readValue(body, AuthResponse.class).token();
    }

    @Test
    void settings_requireAuthentication() throws Exception {
        mockMvc.perform(get("/settings")).andExpect(status().isUnauthorized());
    }

    @Test
    void settings_newAccountGetsDefaults() throws Exception {
        mockMvc.perform(get("/settings").header("Authorization", register("defaults@example.com")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dailyTarget").value(6))
            .andExpect(jsonPath("$.themeVariant").value("slate"))
            .andExpect(jsonPath("$.name").doesNotExist());
    }

    @Test
    void settings_saveThenReadBack_andStayPrivatePerUser() throws Exception {
        String sam = register("sam@example.com");
        String other = register("other@example.com");

        mockMvc.perform(put("/settings").header("Authorization", sam).contentType(MediaType.APPLICATION_JSON).content(SETTINGS))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Sam"));
        mockMvc.perform(get("/settings").header("Authorization", sam))
            .andExpect(jsonPath("$.dailyTarget").value(4))
            .andExpect(jsonPath("$.weeklyReport").value(false))
            .andExpect(jsonPath("$.themeVariant").value("navy"));
        mockMvc.perform(get("/settings").header("Authorization", other))
            .andExpect(jsonPath("$.dailyTarget").value(6));

        // a second save updates the same row rather than adding one
        mockMvc.perform(put("/settings").header("Authorization", sam).contentType(MediaType.APPLICATION_JSON)
                .content(SETTINGS.replace("\"dailyTarget\":4", "\"dailyTarget\":9")))
            .andExpect(jsonPath("$.dailyTarget").value(9));
    }

    @Test
    void settings_invalidValues_return400() throws Exception {
        String auth = register("invalid@example.com");
        mockMvc.perform(put("/settings").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content(SETTINGS.replace("\"dailyTarget\":4", "\"dailyTarget\":0")))
            .andExpect(status().isBadRequest());
        mockMvc.perform(put("/settings").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content(SETTINGS.replace("navy", "neon")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void feedback_isStored_andBlankIsRejected() throws Exception {
        String auth = register("feedback@example.com");
        mockMvc.perform(post("/feedback").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"  Love it  \"}"))
            .andExpect(status().isCreated());
        assertThat(feedbackRepository.findAll()).extracting("message").contains("Love it");

        mockMvc.perform(post("/feedback").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"   \"}"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/feedback").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"hi\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteAccount_wrongPassword_returns403_andKeepsTheAccount() throws Exception {
        String auth = register("keep@example.com");
        mockMvc.perform(delete("/account").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"not-my-password\"}"))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/habits").header("Authorization", auth)).andExpect(status().isOk());
    }

    @Test
    void deleteAccount_removesEverythingAndInvalidatesTheToken() throws Exception {
        String auth = register("gone@example.com");
        mockMvc.perform(put("/settings").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content(SETTINGS))
            .andExpect(status().isOk());
        mockMvc.perform(post("/feedback").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"bye\"}"))
            .andExpect(status().isCreated());

        mockMvc.perform(delete("/account").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"" + PASSWORD + "\"}"))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/habits").header("Authorization", auth)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("gone@example.com", PASSWORD))))
            .andExpect(status().isUnauthorized());
        assertThat(feedbackRepository.findAll()).extracting("message").doesNotContain("bye");
    }
}
