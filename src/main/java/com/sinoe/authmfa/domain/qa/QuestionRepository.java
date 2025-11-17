package com.sinoe.authmfa.domain.qa;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    // Proyección ligera para /student/questions/my
    interface Row {
        Long getId();
        String getTitle();
        Status getStatus();
        Instant getCreatedAt();
    }

    List<Row> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    // Para el tutor (entidad completa)
    List<Question> findByStatusOrderByCreatedAtAsc(Status status);

    List<Question> findByStatusAndScopeOrderByCreatedAtAsc(Status status, Scope scope);

    Page<Question> findByStudentIdOrderByCreatedAtDesc(Long studentId, Pageable pageable);
Page<Question> findByStudentIdAndStatusOrderByCreatedAtDesc(Long studentId, Status status, Pageable pageable);
Page<Question> findByStudentIdAndScopeOrderByCreatedAtDesc(Long studentId, Scope scope, Pageable pageable);
}