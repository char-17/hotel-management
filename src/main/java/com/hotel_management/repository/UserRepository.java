package com.hotel_management.repository;

import com.hotel_management.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    /* Used before an account is created; unlike findByUsername it cannot fail on old duplicate rows */
    boolean existsByUsername(String username);

    // Exclude current user by id (uniqueness check during update):
    boolean existsByUsernameAndIdNot(String username, Long id);

    List<User> findByRole(Integer role);

    /* How many administrators are left, before one is deleted or demoted */
    long countByRole(Integer role);

    /* Paginated version for API list endpoints */
    Page<User> findByRole(Integer role, Pageable pageable);
}
