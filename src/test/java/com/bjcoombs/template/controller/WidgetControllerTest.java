package com.bjcoombs.template.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bjcoombs.template.entity.Role;
import com.bjcoombs.template.entity.User;
import com.bjcoombs.template.entity.Widget;
import com.bjcoombs.template.repository.WidgetRepository;
import com.bjcoombs.template.security.JwtService;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.data.jdbc.core.mapping.AggregateReference;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class WidgetControllerTest {

  private static final String ADMIN_ROLE = "admin";
  private static final String USER_ROLE = "user";
  private static final String ADMIN_ID = "u-admin";
  private static final String USER_ID = "u-user";
  private static final String WIDGET_ID = "w-1";

  @Autowired private WebApplicationContext context;
  @Autowired private JdbcAggregateTemplate template;
  @Autowired private JwtService jwtService;
  @Autowired private WidgetRepository widgetRepository;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.webAppContextSetup(context)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();

    template.insert(new Role(ADMIN_ROLE, "Administrator"));
    template.insert(new Role(USER_ROLE, "Standard user"));
    template.insert(
        new User(
            ADMIN_ID, "Admin", "admin@example.com", "hash", AggregateReference.to(ADMIN_ROLE)));
    template.insert(
        new User(USER_ID, "User", "user@example.com", "hash", AggregateReference.to(USER_ROLE)));
    template.insert(
        new Widget(
            WIDGET_ID, "Existing", "Seeded", 5, Instant.now(), AggregateReference.to(ADMIN_ID)));
  }

  private String auth(final String userId, final String roleId) {
    return "Bearer " + jwtService.generateToken(userId, userId + "@example.com", roleId);
  }

  @Test
  void list_authenticated_returnsWidgets() throws Exception {
    mockMvc
        .perform(get("/api/widgets").header("Authorization", auth(USER_ID, USER_ROLE)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(WIDGET_ID));
  }

  @Test
  void list_unauthenticated_returns401() throws Exception {
    mockMvc.perform(get("/api/widgets")).andExpect(status().isUnauthorized());
  }

  @Test
  void get_existing_returnsWidget() throws Exception {
    mockMvc
        .perform(
            get("/api/widgets/{id}", WIDGET_ID).header("Authorization", auth(USER_ID, USER_ROLE)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Existing"));
  }

  @Test
  void get_missing_returns404() throws Exception {
    mockMvc
        .perform(
            get("/api/widgets/{id}", "missing").header("Authorization", auth(USER_ID, USER_ROLE)))
        .andExpect(status().isNotFound());
  }

  @Test
  void create_validRequest_returns201AndPersists() throws Exception {
    mockMvc
        .perform(
            post("/api/widgets")
                .header("Authorization", auth(USER_ID, USER_ROLE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New\",\"description\":\"d\",\"quantity\":3}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("New"))
        .andExpect(jsonPath("$.createdBy").value(USER_ID));
    assertThat(widgetRepository.count()).isEqualTo(2);
  }

  @Test
  void create_blankName_returns422() throws Exception {
    mockMvc
        .perform(
            post("/api/widgets")
                .header("Authorization", auth(USER_ID, USER_ROLE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"description\":\"d\",\"quantity\":3}"))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void update_existing_modifiesWidget() throws Exception {
    mockMvc
        .perform(
            put("/api/widgets/{id}", WIDGET_ID)
                .header("Authorization", auth(USER_ID, USER_ROLE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated\",\"description\":\"d2\",\"quantity\":9}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Updated"))
        .andExpect(jsonPath("$.quantity").value(9));
  }

  @Test
  void delete_asAdmin_removesWidget() throws Exception {
    mockMvc
        .perform(
            delete("/api/widgets/{id}", WIDGET_ID)
                .header("Authorization", auth(ADMIN_ID, ADMIN_ROLE)))
        .andExpect(status().isNoContent());
    assertThat(widgetRepository.findById(WIDGET_ID)).isEmpty();
  }

  @Test
  void delete_asNonAdmin_returns403() throws Exception {
    mockMvc
        .perform(
            delete("/api/widgets/{id}", WIDGET_ID)
                .header("Authorization", auth(USER_ID, USER_ROLE)))
        .andExpect(status().isForbidden());
  }

  @Test
  void delete_missing_returns404() throws Exception {
    mockMvc
        .perform(
            delete("/api/widgets/{id}", "missing")
                .header("Authorization", auth(ADMIN_ID, ADMIN_ROLE)))
        .andExpect(status().isNotFound());
  }
}
