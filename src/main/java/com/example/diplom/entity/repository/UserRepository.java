package com.example.diplom.entity.repository;

import com.example.diplom.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<Long, User> {
    Optional <User> findByLogin (String login);
}
