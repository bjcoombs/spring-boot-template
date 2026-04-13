package com.bjcoombs.template.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.jdbc.core.mapping.AggregateReference;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("users")
public record User(
    @Id String id,
    String name,
    String email,
    String password,
    @Column("role_id") AggregateReference<Role, String> roleId) {}
