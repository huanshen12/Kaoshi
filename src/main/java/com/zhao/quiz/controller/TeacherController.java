package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.domain.TeacherClassSubjectAssignment;
import com.zhao.quiz.service.ClasseService;
import com.zhao.quiz.service.SubjectService;
import com.zhao.quiz.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ArrayList;

@Controller
@RequestMapping("/teacher")
public class TeacherController {
    @Autowired
    private TeacherService teacherService;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private SubjectService subjectService;

    @RequestMapping("/getAllTeacher")
    public String getAllTeacher(Model model) {
        List<Teacher> teachers = teacherService.getAll();
        model.addAttribute("teachers", teachers);
        return "teacher/teacherList";
    }

    @RequestMapping("/toAddTeacher")
    public String toAddTeacher(Model model) {
        model.addAttribute("allClasses", classeService.getAll());
        model.addAttribute("subjects", subjectService.getActive());
        model.addAttribute("selectedAssignmentKeys", Collections.emptyList());
        return "teacher/teacherAdd";
    }

    @RequestMapping("/addTeacher")
    public String addTeacher(Teacher teacher, String[] assignmentKeys, Model model) {
        Integer teacherId = teacher.getTeacherId();
        List<TeacherClassSubjectAssignment> assignments = parseAssignments(assignmentKeys);
        List<String> selectedAssignmentKeys = toAssignmentKeys(assignments);
        if ((teacher.getSubjectId() == null || teacher.getSubjectId() <= 0) && !assignments.isEmpty()) {
            teacher.setSubjectId(assignments.get(0).getSubjectId());
        }
        List<String> conflicts = teacherService.findExactAssignmentConflicts(teacherId, assignments);
        if (!conflicts.isEmpty()) {
            model.addAttribute("assignmentError", "任教冲突：" + String.join("；", conflicts));
            return renderTeacherForm(model, teacher, selectedAssignmentKeys);
        }
        if (teacherId == null || teacherId == 0) {
            teacherService.addTeacher(teacher);
            teacherId = teacher.getTeacherId();
        } else {
            teacherService.editTeacher(teacher);
        }
        teacherService.saveTeachingAssignments(teacherId, assignments);
        return "redirect:/teacher/getAllTeacher";
    }

    @RequestMapping("/{id}")
    public String toEditTeacher(@PathVariable("id") Integer id, Model model) {
        Teacher teacher = teacherService.getTeacherById(id);
        if (teacher == null) {
            return "redirect:/teacher/getAllTeacher";
        }
        List<TeacherClassSubjectAssignment> assignments = teacherService.queryTeachingAssignmentsByTeacherId(id);
        return renderTeacherForm(model, teacher, toAssignmentKeys(assignments));
    }

    @RequestMapping("/deleteTeacher/{id}")
    public String deleteTeacherById(@PathVariable("id") Integer id) {
        teacherService.deleteTeacherById(id);
        return "redirect:/teacher/getAllTeacher";
    }

    private String renderTeacherForm(Model model, Teacher teacher, List<String> selectedAssignmentKeys) {
        model.addAttribute("teacher", teacher);
        model.addAttribute("allClasses", classeService.getAll());
        model.addAttribute("subjects", subjectService.getActive());
        model.addAttribute("selectedAssignmentKeys", selectedAssignmentKeys == null ? Collections.emptyList() : selectedAssignmentKeys);
        return "teacher/teacherAdd";
    }

    private List<TeacherClassSubjectAssignment> parseAssignments(String[] values) {
        if (values == null || values.length == 0) {
            return Collections.emptyList();
        }
        List<TeacherClassSubjectAssignment> assignments = new ArrayList<>();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null || !seen.add(value)) {
                continue;
            }
            String[] parts = value.split("_");
            if (parts.length != 2) {
                continue;
            }
            try {
                Integer classeId = Integer.parseInt(parts[0]);
                Integer subjectId = Integer.parseInt(parts[1]);
                assignments.add(new TeacherClassSubjectAssignment(classeId, subjectId));
            } catch (NumberFormatException ignored) {
            }
        }
        return assignments;
    }

    private List<String> toAssignmentKeys(List<TeacherClassSubjectAssignment> assignments) {
        if (assignments == null || assignments.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> keys = new ArrayList<>();
        for (TeacherClassSubjectAssignment assignment : assignments) {
            if (assignment != null && assignment.getKey() != null && !assignment.getKey().isEmpty()) {
                keys.add(assignment.getKey());
            }
        }
        return keys;
    }
}
