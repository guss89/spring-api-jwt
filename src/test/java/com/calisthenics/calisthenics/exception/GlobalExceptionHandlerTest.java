package com.calisthenics.calisthenics.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    @RestController
    static class ThrowingController {
        @GetMapping("/forbidden-operation")
        void forbiddenOperation() {
            throw new ForbiddenOperationException("No permitido");
        }

        @GetMapping("/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("No permitido");
        }
    }

    static class Dto {
        @NotBlank(message = "obligatorio")
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    @RestController
    static class MoreThrowingController {
        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("No existe");
        }

        @GetMapping("/profile-missing")
        void profileMissing() {
            throw new ResourceNotFoundException(ErrorCodes.CLIENT_PROFILE_MISSING, "Sin perfil");
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("Duplicado");
        }

        @GetMapping("/conflict-code")
        void conflictCode() {
            throw new ConflictException(ErrorCodes.USERNAME_ALREADY_TAKEN, "Username already exists");
        }

        @GetMapping("/integrity")
        void integrity() {
            throw new DataIntegrityViolationException("x");
        }

        @GetMapping("/business-rule")
        void businessRule() {
            throw new BusinessRuleException(ErrorCodes.CURRENCY_MISMATCH, "Moneda distinta");
        }

        @GetMapping("/illegal")
        void illegal() {
            throw new IllegalArgumentException("Regla");
        }

        @PostMapping("/validate")
        void validate(@Valid @RequestBody Dto dto) {
        }
    }

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController(), new MoreThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void forbiddenOperationException_devuelve403Json() throws Exception {
        mockMvc.perform(get("/forbidden-operation"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("No permitido"))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void accessDeniedException_devuelve403JsonConElMismoFormato() throws Exception {
        mockMvc.perform(get("/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("No permitido"))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void resourceNotFound_devuelve404ConCodeNotFound() throws Exception {
        mockMvc.perform(get("/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe"))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void resourceNotFound_conCodigoPropio_loDevuelve() throws Exception {
        mockMvc.perform(get("/profile-missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CLIENT_PROFILE_MISSING"));
    }

    @Test
    void conflict_devuelve409ConCodeConflict() throws Exception {
        mockMvc.perform(get("/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void conflict_conCodigoPropio_loDevuelve() throws Exception {
        mockMvc.perform(get("/conflict-code"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_ALREADY_TAKEN"));
    }

    @Test
    void dataIntegrity_devuelve409ConCodeConflict() throws Exception {
        mockMvc.perform(get("/integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void businessRuleException_devuelve400ConSuCodigo() throws Exception {
        mockMvc.perform(get("/business-rule"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Moneda distinta"))
                .andExpect(jsonPath("$.code").value("CURRENCY_MISMATCH"));
    }

    @Test
    void illegalArgument_devuelve400ConCodeBusinessRule() throws Exception {
        mockMvc.perform(get("/illegal"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
    }

    @Test
    void validacion_devuelve400ConCodeValidationError() throws Exception {
        mockMvc.perform(post("/validate").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.name").value("obligatorio"));
    }
}
