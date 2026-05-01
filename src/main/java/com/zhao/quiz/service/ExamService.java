package com.zhao.quiz.service;

import com.zhao.quiz.domain.Exam;

import java.util.List;

public interface ExamService {
    List<Exam> getAll();

    int queryCOuntALlExam();

    void AddExam(Exam exam);

    Exam getExamById(Integer id);

    void EditExam(Exam exam);

    void deleteById(Integer id);

    List<Exam> getAllS();

    List<Exam> getAllByClasseId(Integer classeId);

    List<Integer> queryExamClasseIds(Integer examId);

    void saveExamClasseBinding(Integer examId, List<Integer> classeIds);

    boolean canStudentAccessExam(Integer examId, Integer classeId);
}
