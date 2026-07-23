package com.hotel_management.service;


import com.hotel_management.model.User;
import com.hotel_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    //antloume olous tous xristes
    public List<User> getAllUsers() {

        return userRepository.findAll();
    }

    // Найти по username
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public User updateUser(Long id, User updatedUser) {
        return userRepository.findById(id).map(existingUser -> {
            // Проверка: если username меняется
            if (!existingUser.getUsername().equals(updatedUser.getUsername())) {
                // Проверка, что новый username ещё не занят другим пользователем
                if (userRepository.existsByUsernameAndIdNot(updatedUser.getUsername(), id)) {
                    throw new RuntimeException("Username '" + updatedUser.getUsername() + "' is already taken.");
                }
                existingUser.setUsername(updatedUser.getUsername());
            }

            // Обновляем остальные поля
            existingUser.setPassword(updatedUser.getPassword());
            existingUser.setFirstName(updatedUser.getFirstName());
            existingUser.setLastName(updatedUser.getLastName());
            existingUser.setEmail(updatedUser.getEmail());
            existingUser.setGender(updatedUser.getGender());
            existingUser.setDateOfBirth(updatedUser.getDateOfBirth());
            existingUser.setRole(updatedUser.getRole());

            return userRepository.save(existingUser);
        }).orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }


    // Метод для удаления пользователя
    public boolean deleteUser(Long id) {
        // Проверяем, существует ли пользователь с таким ID
        if (userRepository.existsById(id)) {
            userRepository.deleteById(id); // Удаляем пользователя по ID
            return true; // Возвращаем true, если удаление успешно
        } else {
            return false; // Возвращаем false, если пользователь не найден
        }
    }
}
