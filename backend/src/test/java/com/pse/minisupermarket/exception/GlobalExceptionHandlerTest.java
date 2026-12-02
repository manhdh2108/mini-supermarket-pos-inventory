package com.pse.minisupermarket.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-01T07:41:00.123Z"); // 14:41:00.123+07:00

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_INSTANT, VN_ZONE);
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders.standaloneSetup(new TestDummyController())
                .setControllerAdvice(new GlobalExceptionHandler(fixedClock))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void shouldReturn400MalformedRequestWhenJsonInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message").value("Yêu cầu sai định dạng"))
                .andExpect(jsonPath("$.details", hasSize(0)))
                .andExpect(jsonPath("$.path").value("/api/v1/test/validate"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-01T14:41:00.123+07:00"));
    }

    @Test
    void shouldReturn422ValidationErrorWithFieldDetails() throws Exception {
        mockMvc.perform(post("/api/v1/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].field").value("name"))
                .andExpect(jsonPath("$.details[0].reason").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/test/validate"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-01T14:41:00.123+07:00"));
    }

    @Test
    void shouldReturn500InternalErrorWithoutLeakingStackTraceOrSql() throws Exception {
        mockMvc.perform(get("/api/v1/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Lỗi hệ thống, vui lòng thử lại"))
                .andExpect(jsonPath("$.details", hasSize(0)))
                .andExpect(jsonPath("$.path").value("/api/v1/test/boom"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-01T14:41:00.123+07:00"))
                .andExpect(content().string(not(containsString("SELECT"))))
                .andExpect(content().string(not(containsString("RuntimeException"))));
    }

    @Test
    void shouldReturnBusinessExceptionWithCustomDetails() throws Exception {
        mockMvc.perform(get("/api/v1/test/stock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
                .andExpect(jsonPath("$.message").value("Không đủ tồn bán hợp lệ"))
                .andExpect(jsonPath("$.details[0].unitId").value(2))
                .andExpect(jsonPath("$.details[0].requestedBaseQty").value(392))
                .andExpect(jsonPath("$.details[0].availableBaseQty").value(97))
                .andExpect(jsonPath("$.path").value("/api/v1/test/stock"));
    }

    @Test
    void shouldReturn401And403InStandardFormat() throws Exception {
        mockMvc.perform(get("/api/v1/test/unauth"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    record DummyRequest(@NotBlank String name) {
    }

    @RestController
    @RequestMapping("/api/v1/test")
    static class TestDummyController {

        @PostMapping("/validate")
        void validate(@Valid @RequestBody DummyRequest request) {
        }

        @GetMapping("/boom")
        void boom() {
            throw new RuntimeException("SELECT * FROM users failed");
        }

        @GetMapping("/stock")
        void stock() {
            throw new BusinessException(
                    ErrorCode.INSUFFICIENT_STOCK,
                    List.of(Map.of("unitId", 2, "requestedBaseQty", 392, "availableBaseQty", 97))
            );
        }

        @GetMapping("/unauth")
        void unauth() {
            throw new BadCredentialsException("bad");
        }

        @GetMapping("/forbidden")
        void forbidden() {
            throw new AccessDeniedException("denied");
        }
    }
}
