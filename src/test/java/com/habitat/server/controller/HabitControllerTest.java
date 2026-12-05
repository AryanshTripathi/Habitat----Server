package com.habitat.server.controller;

import com.habitat.server.dto.HabitDetailResponse;
import com.habitat.server.dto.HabitRequest;
import com.habitat.server.dto.HabitResponse;
import com.habitat.server.exception.DuplicateCompletionException;
import com.habitat.server.exception.DuplicateScheduleException;
import com.habitat.server.exception.HabitLogNotFoundException;
import com.habitat.server.exception.HabitNotFoundException;
import com.habitat.server.exception.HabitScheduleNotFoundException;
import com.habitat.server.model.Habit;
import com.habitat.server.security.UserPrincipal;
import com.habitat.server.service.HabitService;
import com.habitat.server.testsupport.HabitTestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HabitController.class)
class HabitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private HabitService habitService;

    // Every habitService call is mocked, so the identity behind this principal never reaches it -
    // it only needs to satisfy the security filter chain so requests reach the controller at all.
    // Also attaches a valid CSRF token, since the default auto-configured chain in this slice
    // (our own SecurityConfig isn't picked up by @WebMvcTest) still requires one for unsafe methods.
    private static RequestPostProcessor asUser() {
        UserPrincipal principal = new UserPrincipal(1L, "test@example.com", "hash");
        return request -> {
            SecurityMockMvcRequestPostProcessors.user(principal).postProcessRequest(request);
            return SecurityMockMvcRequestPostProcessors.csrf().postProcessRequest(request);
        };
    }

    @Test
    void getAllHabits_returnsJsonArray() throws Exception {
        HabitResponse habit1 = HabitTestDataFactory.aHabitResponse();
        HabitResponse habit2 = HabitTestDataFactory.aHabitResponse();
        when(habitService.getAllHabits()).thenReturn(List.of(habit1, habit2));

        mockMvc.perform(get("/habits").with(asUser()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getHabitById_existingId_returnsHabitJson() throws Exception {
        HabitResponse base = HabitTestDataFactory.aHabitResponse();
        HabitDetailResponse detail = new HabitDetailResponse(
            base.id(), base.name(), base.description(), base.notes(), base.icon(), base.color(),
            base.unitLabel(), base.frequencyType(), base.reminderEnabled(), base.isActive(), base.tags(),
            base.habitSchedule(), base.createdOn(), base.currentStreak(), base.maxStreak(),
            base.xpPerCompletion(), base.totalXpEarned(), base.completedToday(), base.scheduledToday(),
            base.totalDaysCompleted(), base.weekStatus(), new ArrayList<>(), base.stats()
        );
        when(habitService.getHabitById(1L)).thenReturn(detail);

        mockMvc.perform(get("/habits/1").with(asUser()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Exercise"));
    }

    @Test
    void getHabitById_nonExistentId_returns404() throws Exception {
        when(habitService.getHabitById(99L)).thenThrow(new HabitNotFoundException(99L));

        mockMvc.perform(get("/habits/99").with(asUser()))
            .andExpect(status().isNotFound());
    }

    @Test
    void createHabit_validBody_returnsCreatedHabit() throws Exception {
        HabitRequest request = HabitTestDataFactory.aHabitRequest();
        when(habitService.createHabit(any(HabitRequest.class))).thenReturn(HabitTestDataFactory.aHabitResponse());

        mockMvc.perform(post("/habits").with(asUser())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Exercise"));
    }

    @Test
    void createHabit_invalidColorEnum_returns400_andNeverReachesService() throws Exception {
        String invalidJson = "{\"name\":\"Exercise\",\"color\":\"MAGENTA\"}";

        mockMvc.perform(post("/habits").with(asUser())
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
            .andExpect(status().isBadRequest());

        verify(habitService, never()).createHabit(any());
    }

    @Test
    void updateHabit_validBody_returnsUpdatedHabit() throws Exception {
        HabitRequest request = HabitTestDataFactory.aHabitRequest();
        when(habitService.updateHabit(eq(1L), any(HabitRequest.class))).thenReturn(HabitTestDataFactory.aHabitResponse());

        mockMvc.perform(put("/habits/1").with(asUser())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Exercise"));
    }

    @Test
    void updateHabit_duplicateScheduleDay_returns400() throws Exception {
        HabitRequest request = HabitTestDataFactory.aHabitRequest();
        when(habitService.updateHabit(eq(1L), any(HabitRequest.class)))
            .thenThrow(new DuplicateScheduleException(DayOfWeek.MONDAY, "Exercise"));

        mockMvc.perform(put("/habits/1").with(asUser())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deleteHabit_existingId_returns200_andDelegatesToService() throws Exception {
        mockMvc.perform(delete("/habits/1").with(asUser()))
            .andExpect(status().isOk());

        verify(habitService).deleteHabit(1L);
    }

    @Test
    void deleteHabit_nonExistentId_returns404() throws Exception {
        doThrow(new HabitNotFoundException(99L)).when(habitService).deleteHabit(99L);

        mockMvc.perform(delete("/habits/99").with(asUser()))
            .andExpect(status().isNotFound());
    }

    @Test
    void completeHabit_success_returnsUpdatedHabit() throws Exception {
        HabitResponse base = HabitTestDataFactory.aHabitResponse();
        HabitResponse withStreak = withCurrentStreak(base, 3);
        when(habitService.completeHabit(1L)).thenReturn(withStreak);

        mockMvc.perform(post("/habits/complete/1").with(asUser()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentStreak").value(3));
    }

    @Test
    void completeHabit_nonExistentId_returns404() throws Exception {
        when(habitService.completeHabit(99L)).thenThrow(new HabitNotFoundException(99L));

        mockMvc.perform(post("/habits/complete/99").with(asUser()))
            .andExpect(status().isNotFound());
    }

    @Test
    void completeHabit_notScheduledToday_returns404() throws Exception {
        when(habitService.completeHabit(1L)).thenThrow(new HabitScheduleNotFoundException(1L));

        mockMvc.perform(post("/habits/complete/1").with(asUser()))
            .andExpect(status().isNotFound());
    }

    @Test
    void completeHabit_alreadyCompletedToday_returns400() throws Exception {
        when(habitService.completeHabit(1L))
            .thenThrow(new DuplicateCompletionException("Exercise", LocalDate.now()));

        mockMvc.perform(post("/habits/complete/1").with(asUser()))
            .andExpect(status().isBadRequest());
    }

    @Test
    void undoCompletion_success_returnsUpdatedHabit() throws Exception {
        HabitResponse response = withCurrentStreak(HabitTestDataFactory.aHabitResponse(), 0);
        when(habitService.undoCompletion(1L)).thenReturn(response);

        mockMvc.perform(post("/habits/undo/1").with(asUser()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentStreak").value(0));
    }

    @Test
    void undoCompletion_nonExistentId_returns404() throws Exception {
        when(habitService.undoCompletion(99L)).thenThrow(new HabitNotFoundException(99L));

        mockMvc.perform(post("/habits/undo/99").with(asUser()))
            .andExpect(status().isNotFound());
    }

    @Test
    void undoCompletion_noCompletionToday_returns404() throws Exception {
        when(habitService.undoCompletion(1L))
            .thenThrow(new HabitLogNotFoundException(1L, LocalDate.now()));

        mockMvc.perform(post("/habits/undo/1").with(asUser()))
            .andExpect(status().isNotFound());
    }

    private static HabitResponse withCurrentStreak(HabitResponse base, int currentStreak) {
        return new HabitResponse(
            base.id(), base.name(), base.description(), base.notes(), base.icon(), base.color(),
            base.unitLabel(), base.frequencyType(), base.reminderEnabled(), base.isActive(), base.tags(),
            base.habitSchedule(), base.createdOn(), currentStreak, base.maxStreak(), base.xpPerCompletion(),
            base.totalXpEarned(), base.completedToday(), base.scheduledToday(), base.totalDaysCompleted(),
            base.weekStatus(), base.stats()
        );
    }
}
