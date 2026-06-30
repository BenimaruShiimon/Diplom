package com.example.diplom.entity.repository;

import com.example.diplom.entity.Token;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TokenRepository extends JpaRepository<Long, Token> {
    Optional<Token> findByToken(String token);

    void deleteByToken(String token);
}
