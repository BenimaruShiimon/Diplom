package com.example.diplom.service;

import com.example.diplom.entity.Token;
import com.example.diplom.entity.User;
import com.example.diplom.exception.UnauthorizedException;
import com.example.diplom.repository.TokenRepository;
import com.example.diplom.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тестирование авторизации")
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TokenRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private User testUser;


    @BeforeEach
    void setUp() {
        testUser = new User(1L, "testuser", "testpassword");
    }

    @Test
    @DisplayName("При успешном входе возвращает токен")
    void whenLoginValidatedThatReturnToken() {
        when(userRepository.findByLogin("testuser")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("testpassword", testUser.getPasswordHash())).thenReturn(true);
        when(tokenRepository.save(any(Token.class))).thenAnswer(inv -> inv.getArgument(0));

        String token = authService.login("testuser", "testpassword");
        assertThat(token).isNotNull().isNotBlank();
        assertThat(token).matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"); // UUID format symbols
        verify(tokenRepository).save(any(Token.class));
    }

    @Test
    @DisplayName("Если логин неверный, выбрасывается UnauthorizedException")
    void whenLoginWithWrongPasswordThatShallBeThrowsUnauthorizedException() {
        when(userRepository.findByLogin("testuser")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrongpassword", testUser.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> authService.login("testuser", "wrongpassword"))
                .isInstanceOf(UnauthorizedException.class);

        verify(passwordEncoder).matches("wrongpassword", testUser.getPasswordHash());
        verifyNoInteractions(tokenRepository);
    }

    @Test
    @DisplayName("При выходе из системы токен удаляется")
    void whenLogoutValidatedThatTokenShallBeDeleted() {
        String tokenValue = "test-token";
        doNothing().when(tokenRepository).deleteByToken(tokenValue);
        authService.logout(tokenValue);
        verify(tokenRepository).deleteByToken(tokenValue);
    }
}
