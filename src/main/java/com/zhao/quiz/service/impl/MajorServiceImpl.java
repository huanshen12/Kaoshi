package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Major;
import com.zhao.quiz.mapper.MajorMapper;
import com.zhao.quiz.service.MajorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@Transactional
public class MajorServiceImpl implements MajorService {

    @Autowired
    private MajorMapper majorMapper;

    @Override
    public List<Major> getAll() {
        return majorMapper.getAll();
    }

    @Override
    public List<Major> getActive() {
        return majorMapper.getActive();
    }

    @Override
    public Major getById(Integer majorId) {
        return majorMapper.getById(majorId);
    }

    @Override
    public void add(Major major) {
        majorMapper.add(major);
    }

    @Override
    public void update(Major major) {
        majorMapper.update(major);
    }

    @Override
    public void delete(Integer majorId) {
        majorMapper.delete(majorId);
    }

    @Override
    public List<Integer> querySubjectIdsByMajorAndGrade(Integer majorId, Integer gradeId) {
        if (majorId == null || gradeId == null) {
            return Collections.emptyList();
        }
        return majorMapper.querySubjectIdsByMajorAndGrade(majorId, gradeId);
    }

    @Override
    public void saveMajorGradeSubjects(Integer majorId, Integer gradeId, List<Integer> subjectIds) {
        if (majorId == null || gradeId == null) {
            return;
        }
        majorMapper.clearMajorGradeSubjects(majorId, gradeId);
        if (subjectIds == null) {
            return;
        }
        for (Integer subjectId : subjectIds) {
            if (subjectId == null || subjectId <= 0) {
                continue;
            }
            majorMapper.addMajorGradeSubject(majorId, gradeId, subjectId);
        }
    }
}
