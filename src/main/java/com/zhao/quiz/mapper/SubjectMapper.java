package com.zhao.quiz.mapper;

import com.zhao.quiz.domain.Subject;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SubjectMapper {
    List<Subject> getAll();
    Subject getById(int subjectId);
    int add(Subject subject);
    int update(Subject subject);
    int delete(int subjectId);
    List<Subject> getActive();
}
