package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.mapper.GradeMapper;
import com.zhao.quiz.service.GradeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GradeServiceImpl implements GradeService {

    @Autowired
    private GradeMapper gradeMapper;

    @Override
    public List<Grade> getAll() {
        return gradeMapper.getAll();
    }

    @Override
    public Grade getById(int gradeId) {
        return gradeMapper.getById(gradeId);
    }

    @Override
    public void add(Grade grade) {
        gradeMapper.add(grade);
    }

    @Override
    public void update(Grade grade) {
        gradeMapper.update(grade);
    }

    @Override
    public void delete(int gradeId) {
        gradeMapper.delete(gradeId);
    }

    @Override
    public List<Grade> getActive() {
        return gradeMapper.getActive();
    }
}
