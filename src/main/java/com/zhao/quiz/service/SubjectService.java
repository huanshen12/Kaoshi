package com.zhao.quiz.service;

import com.zhao.quiz.domain.Subject;

import java.util.List;

public interface SubjectService {
    List<Subject> getAll();
    Subject getById(int subjectId);
    void add(Subject subject);
    void update(Subject subject);
    void delete(int subjectId);
    List<Subject> getActive();
}
