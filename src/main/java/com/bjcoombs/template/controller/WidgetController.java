package com.bjcoombs.template.controller;

import com.bjcoombs.template.service.WidgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/widgets")
@Tag(name = "Widgets", description = "Example CRUD resource")
public class WidgetController {

  private final WidgetService widgetService;

  public WidgetController(final WidgetService widgetService) {
    this.widgetService = widgetService;
  }

  @Operation(summary = "List all widgets")
  @GetMapping
  public List<WidgetResponse> list() {
    return widgetService.list().stream().map(WidgetResponse::from).toList();
  }

  @Operation(summary = "Get a widget by id")
  @GetMapping("/{id}")
  public WidgetResponse get(final @PathVariable String id) {
    return WidgetResponse.from(widgetService.get(id));
  }

  @Operation(summary = "Create a widget (any authenticated user)")
  @PostMapping
  public ResponseEntity<WidgetResponse> create(final @Valid @RequestBody WidgetRequest request) {
    final var created =
        widgetService.create(request.name(), request.description(), request.quantity());
    return ResponseEntity.status(HttpStatus.CREATED).body(WidgetResponse.from(created));
  }

  @Operation(summary = "Update a widget")
  @PutMapping("/{id}")
  public WidgetResponse update(
      final @PathVariable String id, final @Valid @RequestBody WidgetRequest request) {
    return WidgetResponse.from(
        widgetService.update(id, request.name(), request.description(), request.quantity()));
  }

  @Operation(summary = "Delete a widget (admin only)")
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(final @PathVariable String id) {
    widgetService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
