package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Exam;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.mapper.ExamMapper;
import com.zhao.quiz.service.ExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class ExamServiceImpl implements ExamService {

    @Autowired
    private ExamMapper examMapper;

    @Override
    public List<Exam> getAll() {
        return examMapper.queryAll();
    }

    @Override
    public int queryCOuntALlExam() {
        return 0;
    }

    @Override
    public void AddExam(Exam exam) {
        examMapper.AddExam(exam);
    }

    @Override
    public Exam getExamById(Integer id) {
        return examMapper.getExamById(id);
    }

    @Override
    public void EditExam(Exam exam) {
        examMapper.EditExam(exam);
    }

    @Override
    public void deleteById(Integer id) {
        examMapper.deleteById(id);
    }

    @Override
    public List<Exam> getAllS() {
        return examMapper.getAllS();
    }

    @Override
    public List<Exam> getAllByClasseId(Integer classeId) {
        if (classeId == null) {
            return Collections.emptyList();
        }
        return examMapper.queryAllByClasseId(classeId);
    }

    @Override
    public List<Integer> queryExamClasseIds(Integer examId) {
        if (examId == null) {
            return Collections.emptyList();
        }
        return examMapper.queryExamClasseIds(examId);
    }

    @Override
    public void saveExamClasseBinding(Integer examId, List<Integer> classeIds) {
        if (examId == null) {
            return;
        }
        examMapper.clearExamClasses(examId);
        if (classeIds == null) {
            return;
        }
        for (Integer classeId : classeIds) {
            if (classeId == null) {
                continue;
            }
            examMapper.addExamClasse(examId, classeId);
        }
    }

    @Override
    public boolean canStudentAccessExam(Integer examId, Integer classeId) {
        if (examId == null || classeId == null) {
            return false;
        }
        return examMapper.countAccessibleByStudentClasse(examId, classeId) > 0;
    }

}
