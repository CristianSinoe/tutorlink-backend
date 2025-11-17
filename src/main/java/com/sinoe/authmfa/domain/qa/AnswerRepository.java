package com.sinoe.authmfa.domain.qa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findByQuestionIdOrderByVersionAsc(Long questionId);
}
