package com.example.diplom.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {

    @NotBlank(message = "Вы забыли ввести ваш логин!")
    private String login;

    @NotBlank(message = "Ведите ваш пароль!")
    private String password;
}
