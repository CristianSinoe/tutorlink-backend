package com.sinoe.authmfa.service;

import com.sinoe.authmfa.domain.qa.*;
import com.sinoe.authmfa.domain.user.User;
import com.sinoe.authmfa.domain.user.UserRepository;
import com.sinoe.authmfa.domain.user.UserRole;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QaService {

    private final UserRepository users;
    private final QuestionRepository questions;
    private final AnswerRepository answers;

    // -------- helpers --------
    public User requireUserByEmail(String email) {
        return users.findByEmail(email).orElseThrow(
                () -> new EntityNotFoundException("user not found: " + email));
    }

    public Question requireQuestion(Long id) {
        return questions.findById(id).orElseThrow(
                () -> new EntityNotFoundException("question not found: " + id));
    }

    public User requireTutor(Long id) {
        return users.findById(id).filter(u -> u.getRole() == UserRole.TUTOR)
                .orElseThrow(() -> new IllegalStateException("must be TUTOR"));
    }

    // -------- creación de pregunta --------
    @Transactional
    public Question createQuestion(Long studentId, Scope scope, String title, String body) {
        var student = users.findById(studentId).orElseThrow();
        var q = Question.builder()
                .student(student)
                .scope(scope)
                .title(title)
                .body(body)
                .status(Status.PENDIENTE)
                .build();
        return questions.save(q);
    }

    // -------- responder o corregir --------
    @Transactional
    public Answer publishOrCorrect(Long tutorId, Long questionId, String body, boolean correction) {
        var tutor = requireTutor(tutorId);
        var q = requireQuestion(questionId);

        if (q.getStatus() == Status.RECHAZADA) {
            throw new IllegalStateException("Pregunta rechazada: no se puede responder/corregir");
        }

        // Si es corrección, debe existir una respuesta previa
        if (correction && q.getCurrentAnswer() == null) {
            throw new IllegalStateException("No hay respuesta previa para corregir");
        }

        // versionado
        int nextVersion = (q.getCurrentAnswer() == null)
                ? 1
                : (q.getCurrentAnswer().getVersion() + 1);

        var ans = Answer.builder()
                .question(q)
                .tutor(tutor)
                .body(body)
                .version(nextVersion)
                .build();

        ans = answers.save(ans);

        // actualizar estado + currentAnswer
        q.setCurrentAnswer(ans);
        q.setRejectReason(null);
        q.setStatus(correction ? Status.CORREGIDA : Status.PUBLICADA);
        questions.save(q);

        return ans;
    }

    // -------- rechazar --------
    @Transactional
    public void reject(Long tutorId, Long questionId, String reason) {
        requireTutor(tutorId);
        var q = requireQuestion(questionId);

        if (q.getStatus() == Status.RECHAZADA)
            return; // idempotente
        if (q.getStatus() == Status.PUBLICADA || q.getStatus() == Status.CORREGIDA) {
            throw new IllegalStateException("No puedes rechazar una pregunta ya respondida");
        }

        q.setStatus(Status.RECHAZADA);
        q.setRejectReason(reason);
        q.setCurrentAnswer(null);
        questions.save(q);
    }

    // -------- reclasificar --------
    @Transactional
    public void reclassify(Long tutorId, Long questionId, Scope newScope) {
        requireTutor(tutorId);
        var q = requireQuestion(questionId);
        if (q.getScope() != newScope) {
            q.setScope(newScope);
            questions.save(q);
        }
    }
}