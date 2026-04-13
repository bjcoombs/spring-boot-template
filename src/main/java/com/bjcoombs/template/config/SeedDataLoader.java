package com.bjcoombs.template.config;

import com.bjcoombs.template.entity.Role;
import com.bjcoombs.template.entity.User;
import com.bjcoombs.template.entity.Widget;
import com.bjcoombs.template.repository.RoleRepository;
import com.bjcoombs.template.repository.UserRepository;
import com.bjcoombs.template.repository.WidgetRepository;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.data.jdbc.core.mapping.AggregateReference;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds a minimal admin/user pair and a sample widget on first startup. Replace or remove this when
 * adapting the template; production seeding should come from a controlled data source, not a
 * hardcoded loader.
 */
@Component
@Profile("!test")
public class SeedDataLoader implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);
  private static final int SAMPLE_WIDGET_QUANTITY = 10;

  private final RoleRepository roleRepository;
  private final UserRepository userRepository;
  private final WidgetRepository widgetRepository;
  private final JdbcAggregateTemplate aggregateTemplate;
  private final PasswordEncoder passwordEncoder;

  public SeedDataLoader(
      final RoleRepository roleRepository,
      final UserRepository userRepository,
      final WidgetRepository widgetRepository,
      final JdbcAggregateTemplate aggregateTemplate,
      final PasswordEncoder passwordEncoder) {
    this.roleRepository = roleRepository;
    this.userRepository = userRepository;
    this.widgetRepository = widgetRepository;
    this.aggregateTemplate = aggregateTemplate;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public void run(final ApplicationArguments args) {
    if (roleRepository.count() > 0) {
      log.info("Seed data already loaded, skipping.");
      return;
    }

    aggregateTemplate.insert(new Role("admin", "Administrator"));
    aggregateTemplate.insert(new Role("user", "Standard user"));

    aggregateTemplate.insert(
        new User(
            "u-admin",
            "Admin",
            "admin@example.com",
            passwordEncoder.encode("admin123"),
            AggregateReference.to("admin")));
    aggregateTemplate.insert(
        new User(
            "u-user",
            "User",
            "user@example.com",
            passwordEncoder.encode("user123"),
            AggregateReference.to("user")));

    aggregateTemplate.insert(
        new Widget(
            "w-sample",
            "Sample widget",
            "An example widget seeded at startup.",
            SAMPLE_WIDGET_QUANTITY,
            Instant.now(),
            AggregateReference.to("u-admin")));

    log.info(
        "Seed data loaded: {} roles, {} users, {} widgets",
        roleRepository.count(),
        userRepository.count(),
        widgetRepository.count());
  }
}
