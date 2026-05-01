package com.zhao.quiz.mapper;

import com.zhao.quiz.domain.Grade;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface GradeMapper {
    List<Grade> getAll();
    Grade getById(int gradeId);
    int add(Grade grade);
    int update(Grade grade);
    int delete(int gradeId);
    List<Grade> getActive();
}
