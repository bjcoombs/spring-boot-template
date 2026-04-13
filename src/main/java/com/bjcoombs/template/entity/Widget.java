package com.bjcoombs.template.entity;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.jdbc.core.mapping.AggregateReference;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("widgets")
public record Widget(
    @Id String id,
    String name,
    String description,
    int quantity,
    @Column("created_at") Instant createdAt,
    @Column("created_by") AggregateReference<User, String> createdBy) {}
