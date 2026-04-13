package com.bjcoombs.template.controller;

import com.bjcoombs.template.entity.Widget;
import java.time.Instant;

public record WidgetResponse(
    String id, String name, String description, int quantity, Instant createdAt, String createdBy) {

  public static WidgetResponse from(final Widget w) {
    return new WidgetResponse(
        w.id(), w.name(), w.description(), w.quantity(), w.createdAt(), w.createdBy().getId());
  }
}
