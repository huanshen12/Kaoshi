package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.mapper.SubjectMapper;
import com.zhao.quiz.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SubjectServiceImpl implements SubjectService {

    @Autowired
    private SubjectMapper subjectMapper;

    @Override
    public List<Subject> getAll() {
        return subjectMapper.getAll();
    }

    @Override
    public Subject getById(int subjectId) {
        return subjectMapper.getById(subjectId);
    }

    @Override
    public void add(Subject subject) {
        subjectMapper.add(subject);
    }

    @Override
    public void update(Subject subject) {
        subjectMapper.update(subject);
    }

    @Override
    public void delete(int subjectId) {
        subjectMapper.delete(subjectId);
    }

    @Override
    public List<Subject> getActive() {
        return subjectMapper.getActive();
    }
}
