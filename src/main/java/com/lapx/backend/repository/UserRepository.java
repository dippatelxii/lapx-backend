package com.lapx.backend.repository;

import com.lapx.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/** Spring Data JPA writes the SQL for these methods automatically. */
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
