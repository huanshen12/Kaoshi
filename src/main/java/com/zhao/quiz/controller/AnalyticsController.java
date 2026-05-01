package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Exam;
import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.Question;
import com.zhao.quiz.domain.Student;
import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.domain.TeacherClassSubjectAssignment;
import com.zhao.quiz.service.AnalyticsService;
import com.zhao.quiz.service.ClasseService;
import com.zhao.quiz.service.ExamService;
import com.zhao.quiz.service.PaperService;
import com.zhao.quiz.service.QuestionService;
import com.zhao.quiz.service.SubjectService;
import com.zhao.quiz.service.TeacherScopeService;
import com.zhao.quiz.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpSession;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/analytics")
public class AnalyticsController {

    @Autowired
    private AnalyticsService analyticsService;
    @Autowired
    private TeacherScopeService teacherScopeService;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private QuestionService questionService;
    @Autowired
    private ExamService examService;
    @Autowired
    private PaperService paperService;
    @Autowired
    private SubjectService subjectService;
    @Autowired
    private TeacherService teacherService;

    @RequestMapping("/student/profile")
    public String studentProfile(Model model, HttpSession session) {
        Student student = (Student) session.getAttribute("loger");
        if (student == null) {
            return "redirect:/foreLogin";
        }
        model.addAttribute("studentId", student.getStudentId());
        return "analytics/studentProfile";
    }

    @RequestMapping("/student/data")
    @ResponseBody
    public Map<String, Object> getStudentData(HttpSession session) {
        Student student = (Student) session.getAttribute("loger");
        if (student == null) {
            Map<String, Object> errorMap = new HashMap<>();
            errorMap.put("error", "未登录");
            return errorMap;
        }
        return analyticsService.getStudentLearningProfile(student.getStudentId());
    }

    @RequestMapping("/teacher/insight")
    public String teacherInsight(Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher == null) {
            return "redirect:/backLogin";
        }
        return "analytics/teacherInsight";
    }

    @RequestMapping("/teacher/classData")
    @ResponseBody
    public Map<String, Object> getClassData(Integer classeId, Integer examId, String questionCourse, Integer subjectId, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher == null) {
            Map<String, Object> errorMap = new HashMap<>();
            errorMap.put("error", "未登录");
            return errorMap;
        }
        if (classeId == null) {
            Map<String, Object> errorMap = new HashMap<>();
            errorMap.put("error", "请先选择班级");
            return errorMap;
        }
        boolean admin = teacherScopeService.isAdmin(teacher);
        Set<Integer> advisorClassIds = teacherScopeService.advisorClassIds(teacher);
        Set<Integer> teachingClassIds = teacherScopeService.teachingClassIds(teacher);
        Set<Integer> allowedSubjectIds = teachingSubjectIdsForClass(teacher, classeId);
        if (!admin && !advisorClassIds.contains(classeId) && !teachingClassIds.contains(classeId)) {
            Map<String, Object> errorMap = new HashMap<>();
            errorMap.put("error", "无权限查看该班级");
            return errorMap;
        }
        Set<Integer> subjectScope = null;
        if (!admin && !advisorClassIds.contains(classeId)) {
            if (allowedSubjectIds.isEmpty()) {
                Map<String, Object> errorMap = new HashMap<>();
                errorMap.put("error", "未配置任课科目，无法查看该班成绩");
                return errorMap;
            }
            if (subjectId != null && subjectId > 0 && !allowedSubjectIds.contains(subjectId)) {
                Map<String, Object> errorMap = new HashMap<>();
                errorMap.put("error", "无权限查看该科目");
                return errorMap;
            }
            if (subjectId == null || subjectId <= 0) {
                subjectScope = allowedSubjectIds;
            }
        }
        return analyticsService.getClassInsight(classeId, examId, questionCourse, subjectId, subjectScope);
    }

    @RequestMapping("/teacher/options")
    @ResponseBody
    public Map<String, Object> teacherFilterOptions(Integer classeId, Integer subjectId, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Map<String, Object> res = new HashMap<>();
        if (teacher == null) {
            res.put("error", "未登录");
            return res;
        }

        boolean admin = teacherScopeService.isAdmin(teacher);
        Set<Integer> allowedClassIds = teacherScopeService.allowedClassIds(teacher);
        Set<Integer> advisorClassIds = teacherScopeService.advisorClassIds(teacher);
        Set<Integer> teachingClassIds = teacherScopeService.teachingClassIds(teacher);

        List<Map<String, Object>> classOptions = new ArrayList<>();
        for (Classe classe : classeService.getAll()) {
            if (!admin && !allowedClassIds.contains(classe.getClasseId())) {
                continue;
            }
            Map<String, Object> item = new HashMap<>();
            item.put("id", classe.getClasseId());
            item.put("name", classe.getClasseName());
            item.put("grade", classe.getClasseGrade());
            item.put("major", classe.getClasseMajor());
            classOptions.add(item);
        }
        res.put("classes", classOptions);

        if (classeId == null || classeId <= 0) {
            res.put("subjectIds", new ArrayList<>());
            res.put("exams", new ArrayList<>());
            return res;
        }
        if (!admin && !allowedClassIds.contains(classeId)) {
            res.put("error", "无权限查看该班级");
            return res;
        }

        Set<Integer> teachingSubjectIds = teachingSubjectIdsForClass(teacher, classeId);
        Map<Integer, Subject> subjectOptionMap = new LinkedHashMap<>();
        List<Map<String, Object>> examOptions = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        for (Exam exam : examService.getAllS()) {
            List<Integer> examClassIds = examService.queryExamClasseIds(exam.getExamId());
            if (!canSeeInsightExam(admin, classeId, subjectId, examClassIds, exam.getPaperId(), allowedClassIds,
                    advisorClassIds, teachingClassIds, teachingSubjectIds)) {
                continue;
            }
            Paper paper = paperService.getPaperById(exam.getPaperId());
            Integer paperSubjectId = paper == null ? null : paper.getSubjectId();
            if (paperSubjectId != null && paperSubjectId > 0) {
                Subject subject = subjectService.getById(paperSubjectId);
                if (subject != null) {
                    subjectOptionMap.put(subject.getSubjectId(), subject);
                }
            }
            Map<String, Object> item = new HashMap<>();
            item.put("id", exam.getExamId());
            String begin = exam.getExamBegin() == null ? "" : sdf.format(exam.getExamBegin());
            item.put("name", "考试#" + exam.getExamId() + (begin.isEmpty() ? "" : "（" + begin + "）"));
            examOptions.add(item);
        }

        List<Map<String, Object>> subjectIdOptions = new ArrayList<>();
        for (Subject s : subjectOptionMap.values()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", s.getSubjectId());
            item.put("name", s.getSubjectName());
            subjectIdOptions.add(item);
        }
        res.put("subjectIds", subjectIdOptions);
        res.put("exams", examOptions);

        return res;
    }

    private boolean canSeeInsightExam(boolean admin, Integer selectedClassId, Integer selectedSubjectId,
                                      List<Integer> examClassIds, Integer paperId,
                                      Set<Integer> allowedClassIds, Set<Integer> advisorClassIds,
                                      Set<Integer> teachingClassIds, Set<Integer> teachingSubjectIds) {
        if (selectedClassId != null) {
            if (!allowedClassIds.contains(selectedClassId) || !examTargetsClass(examClassIds, selectedClassId)) {
                return false;
            }
            Integer paperSubjectId = queryPaperSubjectId(paperId);
            if (selectedSubjectId != null && selectedSubjectId > 0) {
                if (paperSubjectId == null || !paperSubjectId.equals(selectedSubjectId)) {
                    return false;
                }
            }
            if (admin) {
                return true;
            }
            if (advisorClassIds.contains(selectedClassId)) {
                return true;
            }
            return teachingClassIds.contains(selectedClassId)
                    && paperSubjectId != null
                    && teachingSubjectIds.contains(paperSubjectId);
        }
        if (admin) {
            return true;
        }
        if (matchesAnyClass(examClassIds, advisorClassIds)) {
            return true;
        }
        return matchesAnyClass(examClassIds, teachingClassIds) && paperSubjectAllowed(paperId, teachingSubjectIds);
    }

    private boolean examTargetsClass(List<Integer> examClassIds, Integer classId) {
        return examClassIds == null || examClassIds.isEmpty() || examClassIds.contains(classId);
    }

    private boolean matchesAnyClass(List<Integer> examClassIds, Set<Integer> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return false;
        }
        if (examClassIds == null || examClassIds.isEmpty()) {
            return true;
        }
        for (Integer classId : examClassIds) {
            if (classIds.contains(classId)) {
                return true;
            }
        }
        return false;
    }

    private boolean paperSubjectAllowed(Integer paperId, Set<Integer> allowedSubjectIds) {
        if (paperId == null || allowedSubjectIds == null || allowedSubjectIds.isEmpty()) {
            return false;
        }
        Integer subjectId = queryPaperSubjectId(paperId);
        return subjectId != null && subjectId > 0 && allowedSubjectIds.contains(subjectId);
    }

    private Integer queryPaperSubjectId(Integer paperId) {
        Paper paper = paperId == null ? null : paperService.getPaperById(paperId);
        return paper == null ? null : paper.getSubjectId();
    }

    private Set<Integer> teachingSubjectIdsForClass(Teacher teacher, Integer classeId) {
        Set<Integer> subjectIds = new LinkedHashSet<>();
        if (teacher == null || classeId == null) {
            return subjectIds;
        }
        if (teacherScopeService.isAdmin(teacher)) {
            for (Subject subject : subjectService.getActive()) {
                subjectIds.add(subject.getSubjectId());
            }
            return subjectIds;
        }
        List<TeacherClassSubjectAssignment> assignments =
                teacherService.queryTeachingAssignmentsByTeacherId(teacher.getTeacherId());
        for (TeacherClassSubjectAssignment assignment : assignments) {
            if (assignment == null || assignment.getClasseId() == null || assignment.getSubjectId() == null) {
                continue;
            }
            if (assignment.getClasseId().equals(classeId)) {
                subjectIds.add(assignment.getSubjectId());
            }
        }
        return subjectIds;
    }
}
