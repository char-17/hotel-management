package com.hotel_management.repository;

import com.hotel_management.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    // Чтобы исключить текущего пользователя по id (при обновлении):
    boolean existsByUsernameAndIdNot(String username, Long id);

    List<User> findByRole(Integer role);
}
