package com.example.diplom.service;

import com.example.diplom.entity.Token;
import com.example.diplom.entity.User;
import com.example.diplom.exception.UnauthorizedException;
import com.example.diplom.repository.TokenRepository;
import com.example.diplom.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public String login(String login, String rawPassword) {
        User user = userRepository.findByLogin(login).orElseThrow(() -> new UnauthorizedException("Пользователь не найден!"));

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new UnauthorizedException("Неверный пароль!");
        }

        String tokenValue = UUID.randomUUID().toString();
        Token token = new Token();
        token.setToken(tokenValue);
        token.setUser(user);
        tokenRepository.save(token);
        return tokenValue;
    }

    @Transactional
    public void logout(String tokenValue) {
        tokenRepository.deleteByToken(tokenValue);
    }
}
