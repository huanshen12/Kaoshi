package com.zhao.quiz.service;

import com.zhao.quiz.domain.Grade;

import java.util.List;

public interface GradeService {
    List<Grade> getAll();
    Grade getById(int gradeId);
    void add(Grade grade);
    void update(Grade grade);
    void delete(int gradeId);
    List<Grade> getActive();
}
