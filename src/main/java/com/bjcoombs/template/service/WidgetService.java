package com.bjcoombs.template.service;

import com.bjcoombs.template.entity.User;
import com.bjcoombs.template.entity.Widget;
import com.bjcoombs.template.exception.ForbiddenException;
import com.bjcoombs.template.exception.NotFoundException;
import com.bjcoombs.template.repository.WidgetRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.data.jdbc.core.mapping.AggregateReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WidgetService {

  private static final String ADMIN_ROLE = "admin";

  private final WidgetRepository widgetRepository;
  private final JdbcAggregateTemplate aggregateTemplate;
  private final AuthenticatedUserProvider userProvider;

  public WidgetService(
      final WidgetRepository widgetRepository,
      final JdbcAggregateTemplate aggregateTemplate,
      final AuthenticatedUserProvider userProvider) {
    this.widgetRepository = widgetRepository;
    this.aggregateTemplate = aggregateTemplate;
    this.userProvider = userProvider;
  }

  public List<Widget> list() {
    final List<Widget> all = (List<Widget>) widgetRepository.findAll();
    return List.copyOf(all);
  }

  public Widget get(final String id) {
    return widgetRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Widget not found: " + id));
  }

  @Transactional
  public Widget create(final String name, final String description, final int quantity) {
    final User current = userProvider.currentUser();
    final Widget widget =
        new Widget(
            UUID.randomUUID().toString(),
            name,
            description,
            quantity,
            Instant.now(),
            AggregateReference.to(current.id()));
    // Spring Data JDBC: save() on a record with a non-null @Id is treated as
    // UPDATE and silently no-ops on missing rows. Use insert() for new rows.
    return aggregateTemplate.insert(widget);
  }

  @Transactional
  public Widget update(
      final String id, final String name, final String description, final int quantity) {
    final Widget existing = get(id);
    final Widget updated =
        new Widget(
            existing.id(), name, description, quantity, existing.createdAt(), existing.createdBy());
    return widgetRepository.save(updated);
  }

  @Transactional
  public void delete(final String id) {
    final String roleId = userProvider.currentRole().id();
    if (!ADMIN_ROLE.equalsIgnoreCase(roleId)) {
      throw new ForbiddenException("Only admins can delete widgets");
    }
    if (!widgetRepository.existsById(id)) {
      throw new NotFoundException("Widget not found: " + id);
    }
    widgetRepository.deleteById(id);
  }
}
