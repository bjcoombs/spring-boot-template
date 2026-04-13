package com.bjcoombs.template.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import com.bjcoombs.template.entity.Role;
import com.bjcoombs.template.entity.User;
import com.bjcoombs.template.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.data.jdbc.core.mapping.AggregateReference;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

  private static final String EMAIL = "alice@example.com";
  private static final String PASSWORD = "password123";
  private static final String USER_ID = "alice";
  private static final String ROLE_ID = "user";

  @Autowired private WebApplicationContext context;
  @Autowired private JdbcAggregateTemplate template;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private JwtService jwtService;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = webAppContextSetup(context).apply(springSecurity()).build();
    template.insert(new Role(ROLE_ID, "Standard user"));
    template.insert(
        new User(
            USER_ID,
            "Alice",
            EMAIL,
            passwordEncoder.encode(PASSWORD),
            AggregateReference.to(ROLE_ID)));
  }

  private static String json(final String email, final String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  @Test
  void login_validCredentials_returnsTokenAndIdentity() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(EMAIL, PASSWORD)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.userId").value(USER_ID))
        .andExpect(jsonPath("$.role").value(ROLE_ID));
  }

  @Test
  void login_wrongPassword_returns401WithGenericMessage() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(EMAIL, "wrong-password")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").value("unauthorized"))
        .andExpect(jsonPath("$.message").value("Invalid credentials"));
  }

  @Test
  void login_unknownEmail_returns401WithIdenticalMessage() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("ghost@example.com", PASSWORD)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Invalid credentials"));
  }

  @Test
  void login_missingEmail_returns422() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"" + PASSWORD + "\"}"))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void login_malformedEmail_returns422() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("not-an-email", PASSWORD)))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void login_generatedToken_isParseableAndContainsClaims() throws Exception {
    final MvcResult result =
        mockMvc
            .perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json(EMAIL, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();

    final String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    final Jws<Claims> parsed = jwtService.parseToken(token);
    final Claims claims = parsed.getPayload();

    assertThat(claims.getSubject()).isEqualTo(USER_ID);
    assertThat(claims.get("email", String.class)).isEqualTo(EMAIL);
    assertThat(claims.get("role", String.class)).isEqualTo(ROLE_ID);
  }
}
