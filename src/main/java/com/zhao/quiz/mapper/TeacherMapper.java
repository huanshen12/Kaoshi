package com.zhao.quiz.mapper;

import com.zhao.quiz.domain.TeacherAssignmentConflict;
import com.zhao.quiz.domain.TeacherClassSubjectAssignment;
import com.zhao.quiz.domain.Teacher;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@Mapper
public interface TeacherMapper {
    List<Teacher> queryAll();

    void addTeacher(Teacher teacher);

    Teacher queryTeacherById(Integer id);

    void editTeacher(Teacher teacher);

    void deleteTeacherById(Integer id);

    List<Teacher> queryTeacherNotAdvisor();

    Teacher check(Teacher teacher);

    @Select("select count(*) from teacher")
    int queryCountAll();

    List<Integer> queryClasseIdsByTeacherId(Integer teacherId);

    void clearTeacherClasseByTeacherId(Integer teacherId);

    void addTeacherClasse(@Param("teacherId") Integer teacherId, @Param("classeId") Integer classeId);

    List<String> querySubjectNamesByTeacherId(Integer teacherId);

    void clearTeacherSubjectByTeacherId(Integer teacherId);

    void addTeacherSubject(@Param("teacherId") Integer teacherId, @Param("subjectName") String subjectName);

    List<Integer> querySubjectIdsByTeacherId(Integer teacherId);

    void clearTeacherSubjectIdByTeacherId(Integer teacherId);

    void addTeacherSubjectId(@Param("teacherId") Integer teacherId, @Param("subjectId") Integer subjectId);

    List<TeacherAssignmentConflict> queryPrimaryAssignmentConflicts(@Param("teacherId") Integer teacherId,
                                                                    @Param("classeIds") List<Integer> classeIds,
                                                                    @Param("subjectIds") List<Integer> subjectIds);

    List<TeacherAssignmentConflict> queryAuthorizedAssignmentConflicts(@Param("teacherId") Integer teacherId,
                                                                       @Param("classeIds") List<Integer> classeIds,
                                                                       @Param("subjectIds") List<Integer> subjectIds);

    List<TeacherAssignmentConflict> queryExactAssignmentConflicts(@Param("teacherId") Integer teacherId,
                                                                  @Param("assignments") List<TeacherClassSubjectAssignment> assignments);

    List<TeacherClassSubjectAssignment> queryTeachingAssignmentsByTeacherId(Integer teacherId);

    void clearTeacherClassSubjectByTeacherId(Integer teacherId);

    void addTeacherClassSubject(@Param("teacherId") Integer teacherId,
                                @Param("classeId") Integer classeId,
                                @Param("subjectId") Integer subjectId);
}
