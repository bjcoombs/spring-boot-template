package com.bjcoombs.template.controller;

public record LoginResponse(String token, String userId, String role) {}
