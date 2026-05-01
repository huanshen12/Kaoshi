package com.zhao.quiz.mapper;

import com.zhao.quiz.domain.Major;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MajorMapper {
    List<Major> getAll();
    List<Major> getActive();
    Major getById(Integer majorId);
    void add(Major major);
    void update(Major major);
    void delete(Integer majorId);
    List<Integer> querySubjectIdsByMajorAndGrade(@Param("majorId") Integer majorId, @Param("gradeId") Integer gradeId);
    void clearMajorGradeSubjects(@Param("majorId") Integer majorId, @Param("gradeId") Integer gradeId);
    void addMajorGradeSubject(@Param("majorId") Integer majorId, @Param("gradeId") Integer gradeId, @Param("subjectId") Integer subjectId);
}
