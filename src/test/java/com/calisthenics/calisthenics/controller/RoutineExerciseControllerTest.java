package com.calisthenics.calisthenics.controller;

import com.calisthenics.calisthenics.config.CorsConfig;
import com.calisthenics.calisthenics.config.SecurityConfig;
import com.calisthenics.calisthenics.dto.RoutineExerciseResponse;
import com.calisthenics.calisthenics.exception.BusinessRuleException;
import com.calisthenics.calisthenics.exception.ErrorCodes;
import com.calisthenics.calisthenics.exception.ResourceNotFoundException;
import com.calisthenics.calisthenics.model.*;
import com.calisthenics.calisthenics.repository.UserRepository;
import com.calisthenics.calisthenics.security.CustomUserDetailsService;
import com.calisthenics.calisthenics.service.RoutineExerciseService;
import com.calisthenics.calisthenics.service.JwtService;
import com.calisthenics.calisthenics.security.ActiveUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RoutineExerciseController.class)
@Import({SecurityConfig.class, CorsConfig.class, JwtService.class})
@TestPropertySource(properties = "jwt.secret=test-secret-not-real-0123456789-abcdefghijkl")
class RoutineExerciseControllerTest {

    private static final String URL = "/api/v1/routine-exercise";
    private static final String BODY = """
            {"reps":10,"restSeconds":60,"sets":3,"bodyRegionId":1,"exerciseId":2,"routineId":3}
            """;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @MockBean private RoutineExerciseService service;
    @MockBean private CustomUserDetailsService customUserDetailsService;
    @MockBean private UserRepository userRepository;

    @BeforeEach
    void stubActiveUsers() {
        ActiveUsers.stub(userRepository);
    }

    private String auth() {
        return "Bearer " + jwtService.generateToken(1L, "ADMIN");
    }

    private String tokenFor(String role) {
        return "Bearer " + jwtService.generateToken(1L, role);
    }

    private RoutineExerciseResponse response() {
        BodyRegion b = new BodyRegion();
        b.setId(1L);
        Exercise x = new Exercise();
        x.setId(2L);
        Routine r = new Routine();
        r.setId(3L);
        RoutineExercise e = new RoutineExercise();
        e.setId(1L);
        e.setReps(10);
        e.setRestSeconds(60);
        e.setSets(3);
        e.setBodyRegion(b);
        e.setExercise(x);
        e.setRoutine(r);
        return RoutineExerciseResponse.from(e);
    }

    @Test
    void getAll_devuelve200SinRelacionesAnidadas() throws Exception {
        when(service.getAll()).thenReturn(List.of(response()));

        mockMvc.perform(get(URL).header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].routineId").value(3))
                .andExpect(jsonPath("$[0].routine").doesNotExist())
                .andExpect(jsonPath("$[0].exercise").doesNotExist());
    }

    @Test
    void getAll_sinToken_devuelve401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void post_conRequestValido_devuelveResponse() throws Exception {
        when(service.save(any())).thenReturn(response());

        mockMvc.perform(post(URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }


    private static final String BODY_WITH_POSITION = """
            {"reps":10,"restSeconds":60,"sets":3,"bodyRegionId":1,"exerciseId":2,"routineId":3,"position":99}
            """;

    @Test
    void post_conPositionEnJson_seIgnoraYDevuelve200() throws Exception {
        when(service.save(any())).thenReturn(response());

        mockMvc.perform(post(URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_WITH_POSITION))
                .andExpect(status().isOk());
    }

    @Test
    void put_conPositionEnJson_seIgnoraYDevuelve200() throws Exception {
        when(service.update(eq(1L), any())).thenReturn(response());

        mockMvc.perform(put(URL + "/1").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_WITH_POSITION))
                .andExpect(status().isOk());
    }

    private static final String REORDER_URL = URL + "/routine/3/reorder";
    private static final String REORDER_BODY = "{\"ids\":[2,1]}";

    private RoutineExerciseResponse responseWith(Long id, int position) {
        RoutineExerciseResponse r = response();
        r.setId(id);
        r.setPosition(position);
        return r;
    }

    @Test
    void reorder_comoAdmin_devuelve200ConListaEnNuevoOrden() throws Exception {
        when(service.reorder(eq(3L), any()))
                .thenReturn(List.of(responseWith(2L, 1), responseWith(1L, 2)));

        mockMvc.perform(put(REORDER_URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(REORDER_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].position").value(1))
                .andExpect(jsonPath("$[1].id").value(1))
                .andExpect(jsonPath("$[1].position").value(2));
    }

    @Test
    void reorder_comoCoach_devuelve403() throws Exception {
        mockMvc.perform(put(REORDER_URL).header("Authorization", tokenFor("COACH"))
                        .contentType(MediaType.APPLICATION_JSON).content(REORDER_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void reorder_comoClient_devuelve403() throws Exception {
        mockMvc.perform(put(REORDER_URL).header("Authorization", tokenFor("CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(REORDER_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void reorder_listaVacia_devuelve400() throws Exception {
        mockMvc.perform(put(REORDER_URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reorder_sinIds_devuelve400() throws Exception {
        mockMvc.perform(put(REORDER_URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reorder_rutinaInexistente_devuelve404() throws Exception {
        when(service.reorder(eq(3L), any())).thenThrow(new ResourceNotFoundException("Routine not found"));

        mockMvc.perform(put(REORDER_URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(REORDER_BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void reorder_idsInvalidos_devuelve400() throws Exception {
        when(service.reorder(eq(3L), any())).thenThrow(
                new BusinessRuleException(ErrorCodes.INVALID_PARAMETER, "ids invalid"));

        mockMvc.perform(put(REORDER_URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(REORDER_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    private static final String BODY_SIN_SETS = """
            {"reps":10,"restSeconds":60,"bodyRegionId":1,"exerciseId":2,"routineId":3}
            """;
    private static final String BODY_SIN_ROUTINE_ID = """
            {"reps":10,"restSeconds":60,"sets":3,"bodyRegionId":1,"exerciseId":2}
            """;

    @Test
    void post_sinSets_devuelve400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(post(URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_SIN_SETS))
                .andExpect(status().isBadRequest());

        verify(service, never()).save(any());
    }

    @Test
    void post_sinRoutineId_devuelve400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(post(URL).header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_SIN_ROUTINE_ID))
                .andExpect(status().isBadRequest());

        verify(service, never()).save(any());
    }

    @Test
    void put_sinSets_devuelve400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(put(URL + "/1").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_SIN_SETS))
                .andExpect(status().isBadRequest());

        verify(service, never()).update(any(), any());
    }

    @Test
    void put_sinRoutineId_devuelve400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(put(URL + "/1").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_SIN_ROUTINE_ID))
                .andExpect(status().isBadRequest());

        verify(service, never()).update(any(), any());
    }

    @Test
    void put_inexistente_devuelve404() throws Exception {
        when(service.update(eq(99L), any())).thenThrow(new ResourceNotFoundException("no existe"));

        mockMvc.perform(put(URL + "/99").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
    }
}
