package com.bjcoombs.template.service;

import com.bjcoombs.template.controller.LoginRequest;
import com.bjcoombs.template.controller.LoginResponse;
import com.bjcoombs.template.entity.User;
import com.bjcoombs.template.exception.UnauthorizedException;
import com.bjcoombs.template.repository.UserRepository;
import com.bjcoombs.template.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

  // Identical message for unknown email vs wrong password to prevent user enumeration.
  private static final String INVALID_CREDENTIALS = "Invalid credentials";

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public AuthService(
      final UserRepository userRepository,
      final PasswordEncoder passwordEncoder,
      final JwtService jwtService) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
  }

  public LoginResponse login(final LoginRequest request) {
    final User user =
        userRepository
            .findByEmail(request.email())
            .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));

    if (!passwordEncoder.matches(request.password(), user.password())) {
      throw new UnauthorizedException(INVALID_CREDENTIALS);
    }

    final String roleId = user.roleId().getId();
    final String token = jwtService.generateToken(user.id(), user.email(), roleId);
    return new LoginResponse(token, user.id(), roleId);
  }
}
