package com.sinoe.authmfa.web;

import com.sinoe.authmfa.domain.user.User;
import com.sinoe.authmfa.domain.user.UserRepository;
import com.sinoe.authmfa.dto.AuthDtos;
import com.sinoe.authmfa.service.AuditService;
import com.sinoe.authmfa.service.JwtService;
import com.sinoe.authmfa.service.RecaptchaService;
import com.sinoe.authmfa.validation.AgeValidator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository users;
    private final JwtService jwt;
    private final RecaptchaService recaptcha;
    private final AuditService audit;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody AuthDtos.RegisterRequest reqDto, HttpServletRequest http) {
        Long uid = null;
        try {
            boolean human = recaptcha.verify(reqDto.getRecaptchaToken(), http.getRemoteAddr());
            if (!human) {
                audit.log(http, null, "REGISTER", false, "RECAPTCHA_FAIL", "reCAPTCHA inválido");
                return ResponseEntity.badRequest().body(new AuthDtos.ApiMessage("reCAPTCHA inválido"));
            }

            if (!AgeValidator.between15and120(reqDto.getBirthDate())) {
                audit.log(http, null, "REGISTER", false, "AGE_OUT_OF_RANGE", "Edad fuera de rango");
                return ResponseEntity.badRequest()
                        .body(new AuthDtos.ApiMessage("La edad debe estar entre 15 y 120 años"));
            }

            final String email = lower(reqDto.getEmail());
            if (users.existsByEmail(email)) {
                audit.log(http, null, "REGISTER", false, "EMAIL_DUP", "Correo ya registrado");
                return ResponseEntity.badRequest().body(new AuthDtos.ApiMessage("Correo ya registrado"));
            }

            String hash = BCrypt.hashpw(reqDto.getPassword(), BCrypt.gensalt());

            User u = User.builder()
                    .name(trimOrNull(reqDto.getName()))
                    .lastNamePaterno(trimOrNull(reqDto.getLastNamePaterno())) // requerido
                    .lastNameMaterno(trimToNullIfEmpty(reqDto.getLastNameMaterno())) // opcional
                    .email(email)
                    .passwordHash(hash)
                    .role(reqDto.getRole())
                    .career(trimToNullIfEmpty(reqDto.getCareer()))
                    .plan(trimToNullIfEmpty(reqDto.getPlan()))
                    .semester(reqDto.getSemester())
                    .birthDate(reqDto.getBirthDate())
                    .phone(trimToNullIfEmpty(reqDto.getPhone()))
                    .build();

            u = users.save(u);
            uid = u.getId();

            String token = jwt.generate(
                    Map.of("role", u.getRole().name(), "uid", u.getId()),
                    u.getEmail());
            audit.log(http, uid, "REGISTER", true, null, "Usuario registrado");
            return ResponseEntity.ok(AuthDtos.JwtResponse.builder()
                    .token(token)
                    .role(u.getRole().name())
                    .email(u.getEmail())
                    .name(u.getName())
                    .build());

        } catch (Exception ex) {
            audit.log(http, uid, "REGISTER", false, "EXCEPTION", ex.getMessage());
            throw ex;
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthDtos.LoginRequest reqDto, HttpServletRequest http) {
        Long uid = null;
        try {
            boolean human = recaptcha.verify(reqDto.getRecaptchaToken(), http.getRemoteAddr());
            if (!human) {
                audit.log(http, null, "LOGIN", false, "RECAPTCHA_FAIL", "reCAPTCHA inválido");
                return ResponseEntity.badRequest().body(new AuthDtos.ApiMessage("reCAPTCHA inválido"));
            }

            final String email = lower(reqDto.getEmail());
            var opt = users.findByEmail(email);
            if (opt.isEmpty() || !BCrypt.checkpw(reqDto.getPassword(), opt.get().getPasswordHash())) {
                audit.log(http, null, "LOGIN", false, "CREDENTIALS", "Credenciales inválidas");
                return ResponseEntity.status(401).body(new AuthDtos.ApiMessage("Credenciales inválidas"));
            }
            var u = opt.get();
            uid = u.getId();

            String token = jwt.generate(
                    Map.of("role", u.getRole().name(), "uid", u.getId()),
                    u.getEmail());
            audit.log(http, uid, "LOGIN", true, null, "Login ok");
            return ResponseEntity.ok(AuthDtos.JwtResponse.builder()
                    .token(token)
                    .role(u.getRole().name())
                    .email(u.getEmail())
                    .name(u.getName())
                    .build());

        } catch (Exception ex) {
            audit.log(http, uid, "LOGIN", false, "EXCEPTION", ex.getMessage());
            throw ex;
        }
    }

    // -------- helpers --------
    private static String lower(String s) {
        return s == null ? null : s.toLowerCase();
    }

    private static String trimOrNull(String s) {
        if (s == null)
            return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String trimToNullIfEmpty(String s) {
        return trimOrNull(s); // alias semántico para campos opcionales
    }
}
