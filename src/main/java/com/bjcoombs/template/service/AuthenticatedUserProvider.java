package com.bjcoombs.template.service;

import com.bjcoombs.template.entity.Role;
import com.bjcoombs.template.entity.User;
import com.bjcoombs.template.exception.UnauthorizedException;
import com.bjcoombs.template.repository.RoleRepository;
import com.bjcoombs.template.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthenticatedUserProvider {

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;

  public AuthenticatedUserProvider(
      final UserRepository userRepository, final RoleRepository roleRepository) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
  }

  public String currentUserId() {
    final Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || auth.getPrincipal() == null) {
      throw new UnauthorizedException("Not authenticated");
    }
    return (String) auth.getPrincipal();
  }

  public User currentUser() {
    final String userId = currentUserId();
    return userRepository
        .findById(userId)
        .orElseThrow(() -> new UnauthorizedException("Authenticated user not found"));
  }

  public Role currentRole() {
    final User user = currentUser();
    final String roleId = user.roleId().getId();
    return roleRepository
        .findById(roleId)
        .orElseThrow(() -> new IllegalStateException("User has invalid role id: " + roleId));
  }
}
