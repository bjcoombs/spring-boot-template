package com.bjcoombs.template.controller;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WidgetRequest(
    @NotBlank @Size(max = 100) String name,
    @Size(max = 500) String description,
    @Min(0) int quantity) {}
