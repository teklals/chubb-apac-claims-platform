package com.chubb.apac.claims.auth;

import com.chubb.apac.claims.auth.dto.LoginRequest;
import com.chubb.apac.claims.auth.dto.RegisterRequest;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = {"chubb.claims.events"})
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setup() {
        userRepository.deleteAll();
    }

    @Test
    void shouldRegisterAndLoginCustomerAndEnforceRoleAccess() throws Exception {
        RegisterRequest registerReq = RegisterRequest.builder()
                .fullName("Aishwarya Nair")
                .email("aishwarya@example.com")
                .password("Password123!")
                .marketCode("SG")
                .phone("+65-9123-4567")
                .build();

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.user.marketCode").value("SG"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String customerToken = regJson.path("data").path("token").asText();

        // Duplicate email rejected
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Login succeeds
        LoginRequest loginReq = new LoginRequest("aishwarya@example.com", "Password123!");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        // Customer cannot access officers list -> 403
        mockMvc.perform(get("/api/users/officers")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/users/officers"))
                .andExpect(status().isUnauthorized());

        // Seed officer & verify access
        userRepository.save(User.builder()
                .email("officer.sg@chubb.com")
                .passwordHash(passwordEncoder.encode("OfficerPass123!"))
                .fullName("Marcus Lim")
                .role(Role.CLAIMS_OFFICER)
                .marketCode("SG")
                .active(true)
                .build());

        MvcResult officerLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("officer.sg@chubb.com", "OfficerPass123!"))))
                .andExpect(status().isOk())
                .andReturn();

        String officerToken = objectMapper.readTree(officerLogin.getResponse().getContentAsString())
                .path("data").path("token").asText();

        mockMvc.perform(get("/api/users/officers?marketCode=SG")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].email").value("officer.sg@chubb.com"));

        User savedCustomer = userRepository.findByEmailIgnoreCase("aishwarya@example.com").orElseThrow();
        assertThat(passwordEncoder.matches("Password123!", savedCustomer.getPasswordHash())).isTrue();
    }
}
