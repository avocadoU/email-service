package com.crm.email.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CreateLabelRequest {

    @NotBlank(message = "Название метки обязательно")
    @Size(max = 50, message = "Название метки не должно превышать 50 символов")
    private String name;

    @Pattern(
            regexp = "^#([A-Fa-f0-9]{6})$",
            message = "Цвет должен быть в формате HEX, например #FF5733"
    )
    private String color;

    public CreateLabelRequest() {
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setColor(String color) {
        this.color = color;
    }
}