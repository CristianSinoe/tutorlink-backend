package com.sinoe.authmfa.web;

import com.sinoe.authmfa.domain.qa.*;
import com.sinoe.authmfa.dto.QaDtos;
import com.sinoe.authmfa.service.AuditService;
import com.sinoe.authmfa.service.QaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tutor")
@RequiredArgsConstructor
public class TutorController {

    private final QuestionRepository questions;
    private final QaService qa;
    private final AuditService audit;

    // DTOs locales para respuestas consistentes
    record ApiMessage(String message) {
    }

    record AnswerResponse(Long answerId, String status) {
    }

    // Pendientes (con filtro opcional por scope)
    @GetMapping("/questions/pending")
    public ResponseEntity<?> pending(@RequestParam(name = "scope", required = false) Scope scope) {
        List<Question> out = (scope == null)
                ? questions.findByStatusOrderByCreatedAtAsc(Status.PENDIENTE)
                : questions.findByStatusAndScopeOrderByCreatedAtAsc(Status.PENDIENTE, scope);
        return ResponseEntity.ok(out);
    }

    @PostMapping("/questions/{id}/answer")
    public ResponseEntity<?> answer(
            @PathVariable("id") Long id, // <- nombre explícito
            @Valid @RequestBody QaDtos.AnswerRequest dto,
            Authentication auth,
            HttpServletRequest req) {
        var tutor = qa.requireUserByEmail(auth.getName());
        var ans = qa.publishOrCorrect(tutor.getId(), id, dto.getBody(), false);
        audit.log(req, tutor.getId(), "ANSWER", true, null, "publicada");
        return ResponseEntity
                .created(URI.create("/api/student/questions/" + id))
                .body(new AnswerResponse(ans.getId(), ans.getQuestion().getStatus().name()));
    }

    @PostMapping("/questions/{id}/correct")
    public ResponseEntity<?> correct(
            @PathVariable("id") Long id,
            @Valid @RequestBody QaDtos.AnswerRequest dto,
            Authentication auth,
            HttpServletRequest req) {
        var tutor = qa.requireUserByEmail(auth.getName());
        var ans = qa.publishOrCorrect(tutor.getId(), id, dto.getBody(), true);
        audit.log(req, tutor.getId(), "CORRECT", true, null, "corregida");
        return ResponseEntity
                .created(URI.create("/api/student/questions/" + id))
                .body(new AnswerResponse(ans.getId(), ans.getQuestion().getStatus().name()));
    }

    @PostMapping("/questions/{id}/reject")
    public ResponseEntity<?> reject(
            @PathVariable("id") Long id,
            @Valid @RequestBody QaDtos.RejectRequest dto,
            Authentication auth,
            HttpServletRequest req) {
        var tutor = qa.requireUserByEmail(auth.getName());
        qa.reject(tutor.getId(), id, dto.getReason());
        audit.log(req, tutor.getId(), "REJECT", true, null, dto.getReason());
        return ResponseEntity.ok(new ApiMessage("REJECTED"));
    }

    @PostMapping("/questions/{id}/reclassify")
    public ResponseEntity<?> reclassify(
            @PathVariable("id") Long id,
            @Valid @RequestBody QaDtos.ReclassifyRequest dto,
            Authentication auth,
            HttpServletRequest req) {
        var tutor = qa.requireUserByEmail(auth.getName());
        qa.reclassify(tutor.getId(), id, dto.getScope());
        audit.log(req, tutor.getId(), "RECLASSIFY", true, null, "to " + dto.getScope());
        return ResponseEntity.ok(new ApiMessage("RECLASSIFIED"));
    }
}
