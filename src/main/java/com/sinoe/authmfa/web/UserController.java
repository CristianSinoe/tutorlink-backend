package com.sinoe.authmfa.web;

import com.sinoe.authmfa.domain.user.User;
import com.sinoe.authmfa.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            return ResponseEntity.status(401).body(new ApiMessage("Usuario no autenticado"));
        }

        // En tu JwtAuthFilter el "username" suele ser el email
        String email = auth.getName();

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return ResponseEntity.status(404).body(new ApiMessage("Usuario no encontrado"));
        }

        // lastName (legacy): concatena paterno + materno si existe
        String legacyLastName = Stream.of(user.getLastNamePaterno(), user.getLastNameMaterno())
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" "));

        MeResponse dto = new MeResponse(
                user.getId(),
                user.getName(),
                user.getLastNamePaterno(),
                user.getLastNameMaterno(),
                legacyLastName, // <- compatibilidad para front antiguo
                user.getEmail(),
                user.getRole().name(),
                user.getPhone(),
                user.getBirthDate() == null ? null : user.getBirthDate().toString());
        return ResponseEntity.ok(dto);
    }

    // DTOs mínimos locales para no tocar otros archivos
    record MeResponse(
            Long id,
            String name,
            String lastNamePaterno,
            String lastNameMaterno,
            String lastName, // <- legacy (concat paterno + materno)
            String email,
            String role,
            String phone,
            String birthDate) {
    }

    record ApiMessage(String message) {
    }
}
