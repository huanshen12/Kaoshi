package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.domain.TeacherAssignmentConflict;
import com.zhao.quiz.domain.TeacherClassSubjectAssignment;
import com.zhao.quiz.mapper.ClasseMapper;
import com.zhao.quiz.mapper.SubjectMapper;
import com.zhao.quiz.mapper.TeacherMapper;
import com.zhao.quiz.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Transactional
@Service
public class TeacherServiceImpl implements TeacherService {
    @Autowired
    private TeacherMapper teacherMapper;
    @Autowired
    private ClasseMapper classeMapper;
    @Autowired
    private SubjectMapper subjectMapper;

    @Override
    public List<Teacher> getAll() {
        return teacherMapper.queryAll();
    }

    @Override
    public void addTeacher(Teacher teacher) {
        teacherMapper.addTeacher(teacher);
    }

    @Override
    public Teacher getTeacherById(Integer id) {
        return teacherMapper.queryTeacherById(id);
    }

    @Override
    public void editTeacher(Teacher teacher) {
        teacherMapper.editTeacher(teacher);
    }

    @Override
    public void deleteTeacherById(Integer id) {
        classeMapper.clearAdvisorByTeacherId(id);
        teacherMapper.clearTeacherClassSubjectByTeacherId(id);
        teacherMapper.clearTeacherClasseByTeacherId(id);
        teacherMapper.clearTeacherSubjectByTeacherId(id);
        teacherMapper.clearTeacherSubjectIdByTeacherId(id);
        teacherMapper.deleteTeacherById(id);
    }

    @Override
    public List<Teacher> queryTeacherNotAdvisor() {
        return teacherMapper.queryTeacherNotAdvisor();
    }

    @Override
    public Teacher check(Teacher teacher) {
        return teacherMapper.check(teacher);
    }

    @Override
    public int queryCountAll() {
        return teacherMapper.queryCountAll();
    }

    @Override
    public List<Integer> queryClasseIdsByTeacherId(Integer teacherId) {
        if (teacherId == null) {
            return Collections.emptyList();
        }
        return teacherMapper.queryClasseIdsByTeacherId(teacherId);
    }

    @Override
    public void saveTeacherClasseBinding(Integer teacherId, List<Integer> classeIds) {
        if (teacherId == null) {
            return;
        }
        teacherMapper.clearTeacherClasseByTeacherId(teacherId);
        if (classeIds == null) {
            return;
        }
        for (Integer classeId : classeIds) {
            if (classeId == null) {
                continue;
            }
            teacherMapper.addTeacherClasse(teacherId, classeId);
        }
    }

    @Override
    public List<String> querySubjectNamesByTeacherId(Integer teacherId) {
        if (teacherId == null) {
            return Collections.emptyList();
        }
        return teacherMapper.querySubjectNamesByTeacherId(teacherId);
    }

    @Override
    public void saveTeacherSubjectBinding(Integer teacherId, List<String> subjectNames) {
        if (teacherId == null) {
            return;
        }
        teacherMapper.clearTeacherSubjectByTeacherId(teacherId);
        if (subjectNames == null) {
            return;
        }
        for (String subjectName : subjectNames) {
            if (subjectName == null) {
                continue;
            }
            String clean = subjectName.trim();
            if (clean.isEmpty()) {
                continue;
            }
            teacherMapper.addTeacherSubject(teacherId, clean);
        }
    }

    @Override
    public List<Integer> querySubjectIdsByTeacherId(Integer teacherId) {
        if (teacherId == null) {
            return Collections.emptyList();
        }
        return teacherMapper.querySubjectIdsByTeacherId(teacherId);
    }

    @Override
    public void saveTeacherSubjectIdBinding(Integer teacherId, List<Integer> subjectIds) {
        if (teacherId == null) {
            return;
        }
        teacherMapper.clearTeacherSubjectIdByTeacherId(teacherId);
        if (subjectIds == null) {
            return;
        }
        for (Integer subjectId : subjectIds) {
            if (subjectId == null) {
                continue;
            }
            teacherMapper.addTeacherSubjectId(teacherId, subjectId);
        }
    }

    @Override
    public List<String> findAssignmentConflicts(Integer teacherId, List<Integer> classeIds, List<Integer> subjectIds) {
        if (classeIds == null || classeIds.isEmpty() || subjectIds == null || subjectIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<TeacherAssignmentConflict> conflicts = new ArrayList<>();
        List<TeacherAssignmentConflict> primaryConflicts = teacherMapper.queryPrimaryAssignmentConflicts(teacherId, classeIds, subjectIds);
        if (primaryConflicts != null) {
            conflicts.addAll(primaryConflicts);
        }
        List<TeacherAssignmentConflict> authorizedConflicts = teacherMapper.queryAuthorizedAssignmentConflicts(teacherId, classeIds, subjectIds);
        if (authorizedConflicts != null) {
            conflicts.addAll(authorizedConflicts);
        }
        if (conflicts == null || conflicts.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> uniqueMessages = new LinkedHashSet<>();
        for (TeacherAssignmentConflict conflict : conflicts) {
            uniqueMessages.add(formatConflict(conflict));
        }
        return new ArrayList<>(uniqueMessages);
    }

    @Override
    public List<TeacherClassSubjectAssignment> queryTeachingAssignmentsByTeacherId(Integer teacherId) {
        if (teacherId == null) {
            return Collections.emptyList();
        }
        List<TeacherClassSubjectAssignment> assignments = teacherMapper.queryTeachingAssignmentsByTeacherId(teacherId);
        if (assignments == null || !assignments.isEmpty()) {
            return assignments == null ? Collections.emptyList() : assignments;
        }
        List<Integer> classeIds = teacherMapper.queryClasseIdsByTeacherId(teacherId);
        List<Integer> subjectIds = teacherMapper.querySubjectIdsByTeacherId(teacherId);
        if ((subjectIds == null || subjectIds.isEmpty())) {
            Teacher teacher = teacherMapper.queryTeacherById(teacherId);
            if (teacher != null && teacher.getSubjectId() != null && teacher.getSubjectId() > 0) {
                subjectIds = Collections.singletonList(teacher.getSubjectId());
            }
        }
        if (classeIds == null || subjectIds == null) {
            return Collections.emptyList();
        }
        List<TeacherClassSubjectAssignment> legacyAssignments = new ArrayList<>();
        for (Integer classeId : classeIds) {
            if (classeId == null) {
                continue;
            }
            for (Integer subjectId : subjectIds) {
                if (subjectId == null) {
                    continue;
                }
                legacyAssignments.add(new TeacherClassSubjectAssignment(classeId, subjectId));
            }
        }
        return legacyAssignments;
    }

    @Override
    public void saveTeachingAssignments(Integer teacherId, List<TeacherClassSubjectAssignment> assignments) {
        if (teacherId == null) {
            return;
        }
        teacherMapper.clearTeacherClassSubjectByTeacherId(teacherId);
        teacherMapper.clearTeacherClasseByTeacherId(teacherId);
        teacherMapper.clearTeacherSubjectByTeacherId(teacherId);
        teacherMapper.clearTeacherSubjectIdByTeacherId(teacherId);
        if (assignments == null) {
            return;
        }
        Set<Integer> classeIds = new LinkedHashSet<>();
        Set<Integer> subjectIds = new LinkedHashSet<>();
        Set<String> keys = new LinkedHashSet<>();
        for (TeacherClassSubjectAssignment assignment : assignments) {
            if (assignment == null || assignment.getClasseId() == null || assignment.getSubjectId() == null) {
                continue;
            }
            String key = assignment.getClasseId() + "_" + assignment.getSubjectId();
            if (!keys.add(key)) {
                continue;
            }
            teacherMapper.addTeacherClassSubject(teacherId, assignment.getClasseId(), assignment.getSubjectId());
            classeIds.add(assignment.getClasseId());
            subjectIds.add(assignment.getSubjectId());
        }
        for (Integer classeId : classeIds) {
            teacherMapper.addTeacherClasse(teacherId, classeId);
        }
        for (Integer subjectId : subjectIds) {
            teacherMapper.addTeacherSubjectId(teacherId, subjectId);
            Subject subject = subjectMapper.getById(subjectId);
            if (subject != null && subject.getSubjectName() != null && !subject.getSubjectName().trim().isEmpty()) {
                teacherMapper.addTeacherSubject(teacherId, subject.getSubjectName().trim());
            }
        }
    }

    @Override
    public List<String> findExactAssignmentConflicts(Integer teacherId, List<TeacherClassSubjectAssignment> assignments) {
        if (assignments == null || assignments.isEmpty()) {
            return Collections.emptyList();
        }
        List<TeacherAssignmentConflict> conflicts = teacherMapper.queryExactAssignmentConflicts(teacherId, assignments);
        if (conflicts == null || conflicts.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> uniqueMessages = new LinkedHashSet<>();
        for (TeacherAssignmentConflict conflict : conflicts) {
            uniqueMessages.add(formatConflict(conflict));
        }
        return new ArrayList<>(uniqueMessages);
    }

    private String formatConflict(TeacherAssignmentConflict conflict) {
        String teacherName = clean(conflict.getTeacherName(), "教师ID:" + conflict.getTeacherId());
        String className = joinClassName(conflict);
        String subjectName = clean(conflict.getSubjectName(), "未配置科目");
        return teacherName + " 已负责 " + className + " 的 " + subjectName;
    }

    private String joinClassName(TeacherAssignmentConflict conflict) {
        List<String> parts = new ArrayList<>();
        addIfPresent(parts, conflict.getClasseGrade());
        addIfPresent(parts, conflict.getClasseMajor());
        addIfPresent(parts, conflict.getClasseName());
        if (parts.isEmpty()) {
            return "班级ID:" + conflict.getClasseId();
        }
        return String.join(" / ", parts);
    }

    private void addIfPresent(List<String> parts, String value) {
        if (value != null && !value.trim().isEmpty()) {
            parts.add(value.trim());
        }
    }

    private String clean(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }
}
