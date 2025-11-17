package com.sinoe.authmfa.dto;

import com.sinoe.authmfa.domain.qa.Scope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

public class QaDtos {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NewQuestion {
        @NotNull
        private Scope scope;
        @NotBlank
        @Size(min = 4, max = 200)
        private String title;
        @NotBlank
        @Size(min = 10, max = 4000)
        private String body;
        @NotBlank
        private String recaptchaToken;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AnswerRequest {
        @NotBlank
        @Size(min = 5, max = 8000)
        private String body;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RejectRequest {
        @NotBlank
        @Size(min = 5, max = 1000)
        private String reason;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReclassifyRequest {
        @NotNull
        private Scope scope;
    }
}
