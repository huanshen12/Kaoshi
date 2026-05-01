package com.zhao.quiz.service;

import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.domain.TeacherClassSubjectAssignment;

import java.util.List;

public interface TeacherService {
    List<Teacher> getAll();

    void addTeacher(Teacher teacher);

    Teacher getTeacherById(Integer id);

    void editTeacher(Teacher teacher);

    void deleteTeacherById(Integer id);

    List<Teacher> queryTeacherNotAdvisor();

    Teacher check(Teacher teacher);

    int queryCountAll();

    List<Integer> queryClasseIdsByTeacherId(Integer teacherId);

    void saveTeacherClasseBinding(Integer teacherId, List<Integer> classeIds);

    List<String> querySubjectNamesByTeacherId(Integer teacherId);

    void saveTeacherSubjectBinding(Integer teacherId, List<String> subjectNames);

    List<Integer> querySubjectIdsByTeacherId(Integer teacherId);

    void saveTeacherSubjectIdBinding(Integer teacherId, List<Integer> subjectIds);

    List<String> findAssignmentConflicts(Integer teacherId, List<Integer> classeIds, List<Integer> subjectIds);

    List<TeacherClassSubjectAssignment> queryTeachingAssignmentsByTeacherId(Integer teacherId);

    void saveTeachingAssignments(Integer teacherId, List<TeacherClassSubjectAssignment> assignments);

    List<String> findExactAssignmentConflicts(Integer teacherId, List<TeacherClassSubjectAssignment> assignments);
}
