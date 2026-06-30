package com.example.diplom.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RenameFileRequest {

    @NotBlank(message = "Вы забыли ввести новое имя файла!")
    private String name;
}
