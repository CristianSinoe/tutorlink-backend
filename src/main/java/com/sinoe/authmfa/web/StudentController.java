package com.sinoe.authmfa.web;

import com.sinoe.authmfa.domain.qa.AnswerRepository;
import com.sinoe.authmfa.domain.qa.Question;
import com.sinoe.authmfa.domain.qa.QuestionRepository;
import com.sinoe.authmfa.domain.qa.Scope;
import com.sinoe.authmfa.domain.qa.Status;
import com.sinoe.authmfa.dto.QaDtos;
import com.sinoe.authmfa.dto.common.PagedResponse;
import com.sinoe.authmfa.dto.qa.AnswerHistoryDto;
import com.sinoe.authmfa.dto.qa.QuestionDetailDto;
import com.sinoe.authmfa.dto.qa.QuestionSummaryDto;
import com.sinoe.authmfa.mapper.QaMapper;
import com.sinoe.authmfa.service.AuditService;
import com.sinoe.authmfa.service.QaService;
import com.sinoe.authmfa.service.RecaptchaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentController {

    private final QaService qa;
    private final RecaptchaService recaptcha;
    private final AuditService audit;
    private final QuestionRepository questions;
    private final AnswerRepository answers;

    // ---- DTO local simple para mensajes ----
    record ApiMessage(String message) {
    }

    // ---- DTO local para respuesta de creación ----
    record CreateQuestionResponse(Long id, String status) {
    }

    // =========================
    // 1) Crear pregunta
    // =========================
    @PostMapping("/questions")
    public ResponseEntity<?> create(
            @Valid @RequestBody QaDtos.NewQuestion dto,
            Authentication auth,
            HttpServletRequest req) {
        final String email = auth.getName();
        final String clientIp = realIp(req);

        try {
            boolean human = recaptcha.verify(dto.getRecaptchaToken(), clientIp);
            if (!human) {
                audit.log(req, null, "CREATE_QUESTION", false, "RECAPTCHA_FAIL", "reCAPTCHA inválido");
                return ResponseEntity.badRequest().body(new ApiMessage("reCAPTCHA inválido"));
            }

            var user = qa.requireUserByEmail(email);
            var q = qa.createQuestion(user.getId(), dto.getScope(), dto.getTitle(), dto.getBody());

            audit.log(req, user.getId(), "CREATE_QUESTION", true, null, "creada");

            return ResponseEntity
                    .created(URI.create("/api/student/questions/" + q.getId()))
                    .body(new CreateQuestionResponse(q.getId(), q.getStatus().name()));

        } catch (IllegalArgumentException ex) {
            // Por ejemplo, scope inválido u otra validación controlada
            audit.log(req, null, "CREATE_QUESTION", false, "BAD_REQUEST", ex.getMessage());
            return ResponseEntity.badRequest().body(new ApiMessage(ex.getMessage()));

        } catch (Exception ex) {
            audit.log(req, null, "CREATE_QUESTION", false, "EXCEPTION", ex.getMessage());
            return ResponseEntity.internalServerError().body(new ApiMessage("Error creando la pregunta"));
        }
    }

    // =========================
    // 2) Listar mis preguntas (paginado + filtros)
    // =========================
    @GetMapping("/questions/my")
    public ResponseEntity<?> myQuestions(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String scope) {
        var u = qa.requireUserByEmail(auth.getName());
        var pageable = PageRequest.of(page, size);

        Page<Question> p;
        if (status != null && !status.isBlank()) {
            p = questions.findByStudentIdAndStatusOrderByCreatedAtDesc(
                    u.getId(), parseStatus(status), pageable);
        } else if (scope != null && !scope.isBlank()) {
            p = questions.findByStudentIdAndScopeOrderByCreatedAtDesc(
                    u.getId(), parseScope(scope), pageable);
        } else {
            p = questions.findByStudentIdOrderByCreatedAtDesc(u.getId(), pageable);
        }

        List<QuestionSummaryDto> content = p.getContent()
                .stream()
                .map(QaMapper::toSummary)
                .toList();

        return ResponseEntity.ok(
                new PagedResponse<>(content, page, size, p.getTotalElements(), p.getTotalPages()));
    }

    // =========================
    // 3) Detalle de mi pregunta (DTO limpio)
    // =========================
    @GetMapping("/questions/{id}")
    public ResponseEntity<?> getOwnQuestion(
            @PathVariable("id") Long id,
            Authentication auth) {
        var u = qa.requireUserByEmail(auth.getName());
        var q = questions.findById(id).orElse(null);

        if (q == null || !q.getStudent().getId().equals(u.getId())) {
            return ResponseEntity.status(404).body(new ApiMessage("No encontrada"));
        }
        QuestionDetailDto dto = QaMapper.toDetail(q);
        return ResponseEntity.ok(dto);
    }

    // =========================
    // 4) Historial de respuestas (versionado)
    // =========================
    @GetMapping("/questions/{id}/answers")
    public ResponseEntity<?> getAnswerHistory(@PathVariable("id") Long id, Authentication auth) {
        var u = qa.requireUserByEmail(auth.getName());
        var q = questions.findById(id).orElse(null);
        if (q == null || !q.getStudent().getId().equals(u.getId())) {
            return ResponseEntity.status(404).body(new ApiMessage("No encontrada"));
        }

        var list = answers.findByQuestionIdOrderByVersionAsc(id)
                .stream()
                .map(QaMapper::toHistory)
                .toList();

        return ResponseEntity.ok(list);
    }

    // --------- helpers ----------
    private static String realIp(HttpServletRequest req) {
        String xf = req.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            int comma = xf.indexOf(',');
            return comma > 0 ? xf.substring(0, comma).trim() : xf.trim();
        }
        return req.getRemoteAddr();
    }

    private static Status parseStatus(String raw) {
        try {
            return Status.valueOf(raw.toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("status inválido: " + raw);
        }
    }

    private static Scope parseScope(String raw) {
        try {
            return Scope.valueOf(raw.toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("scope inválido: " + raw);
        }
    }
}
