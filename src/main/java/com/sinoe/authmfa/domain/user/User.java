package com.sinoe.authmfa.domain.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.Period;

@Entity
@Table(name = "tl_users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    // @Column(name="last_name", nullable=false, length=120)
    // private String lastName;

    @Column(name = "last_name_paterno", nullable = false, length = 120)
    private String lastNamePaterno;

    @Column(name = "last_name_materno", length = 120)
    private String lastNameMaterno;

    @Column(nullable = false, unique = true, length = 190)
    private String email;

    @JsonIgnore // <- nunca exponer
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role; // ESTUDIANTE | TUTOR

    // Datos estudiante (opcionales si es tutor)
    private String career;
    private String plan;
    private Integer semester;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    private String phone;

    public int getAge() {
        return Period.between(birthDate, LocalDate.now()).getYears();
    }
}
