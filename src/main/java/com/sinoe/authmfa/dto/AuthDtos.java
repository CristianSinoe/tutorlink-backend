package com.sinoe.authmfa.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sinoe.authmfa.domain.user.UserRole;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

public class AuthDtos {

    // Regex que permite letras con acentos, ñ, ü, espacios, guion y apóstrofo
    public static final String NAME_REGEX = "^[A-Za-zÁÉÍÓÚáéíóúÑñÜü\\s'’-]{2,60}$";
    public static final String PHONE_MX_10 = "^[0-9]{10}$";

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RegisterRequest {

        @NotBlank
        @Pattern(regexp = NAME_REGEX, message = "Nombre inválido")
        private String name;

        // ✅ Nuevo: Apellido paterno obligatorio
        @NotBlank
        @Pattern(regexp = NAME_REGEX, message = "Apellido paterno inválido")
        private String lastNamePaterno;

        // ✅ Nuevo: Apellido materno opcional
        @Pattern(regexp = NAME_REGEX, message = "Apellido materno inválido")
        private String lastNameMaterno;

        @NotBlank
        @Email
        private String email;

        @NotBlank
        @Size(min = 8, max = 72)
        private String password;

        @NotNull
        private UserRole role;

        // Solo si el rol es ESTUDIANTE
        private String career;
        private String plan;
        private Integer semester;

        @NotNull
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate birthDate;

        @NotBlank
        @Pattern(regexp = PHONE_MX_10, message = "Teléfono debe tener 10 dígitos")
        private String phone;

        @NotBlank
        private String recaptchaToken;

        // ⚙️ Compatibilidad temporal (si aún te llega "lastName" desde el frontend
        // antiguo)
        public String getLastName() {
            return lastNamePaterno;
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LoginRequest {
        @NotBlank
        @Email
        private String email;

        @NotBlank
        private String password;

        @NotBlank
        private String recaptchaToken;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class JwtResponse {
        private String token;
        private String role;
        private String email;
        private String name;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApiMessage {
        private String message;
    }
}
