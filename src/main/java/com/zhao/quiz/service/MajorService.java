package com.zhao.quiz.service;

import com.zhao.quiz.domain.Major;

import java.util.List;

public interface MajorService {
    List<Major> getAll();
    List<Major> getActive();
    Major getById(Integer majorId);
    void add(Major major);
    void update(Major major);
    void delete(Integer majorId);
    List<Integer> querySubjectIdsByMajorAndGrade(Integer majorId, Integer gradeId);
    void saveMajorGradeSubjects(Integer majorId, Integer gradeId, List<Integer> subjectIds);
}
