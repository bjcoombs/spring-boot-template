package com.bjcoombs.template.repository;

import com.bjcoombs.template.entity.User;
import java.util.Optional;
import org.springframework.data.repository.CrudRepository;

public interface UserRepository extends CrudRepository<User, String> {
  Optional<User> findByEmail(String email);
}
