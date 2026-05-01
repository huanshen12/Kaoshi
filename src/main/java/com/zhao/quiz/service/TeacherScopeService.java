package com.zhao.quiz.service;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.Question;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.mapper.PaperMapper;
import com.zhao.quiz.mapper.QuestionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TeacherScopeService {

    private static final Logger log = LoggerFactory.getLogger(TeacherScopeService.class);

    @Autowired
    private TeacherService teacherService;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private QuestionMapper questionMapper;
    @Autowired
    private PaperMapper paperMapper;

    public Teacher currentTeacher(HttpSession session) {
        return (Teacher) session.getAttribute("logerd");
    }

    public boolean isAdmin(Teacher teacher) {
        return teacher != null && teacher.getPower() == 1;
    }

    public Set<Integer> allowedClassIds(Teacher teacher) {
        Set<Integer> allowed = new HashSet<>();
        if (teacher == null) {
            return allowed;
        }
        if (isAdmin(teacher)) {
            List<Classe> classes = classeService.getAll();
            for (Classe classe : classes) {
                allowed.add(classe.getClasseId());
            }
            return allowed;
        }
        allowed.addAll(teachingClassIds(teacher));
        allowed.addAll(advisorClassIds(teacher));
        return allowed;
    }

    public Set<Integer> teachingClassIds(Teacher teacher) {
        Set<Integer> ids = new HashSet<>();
        if (teacher == null) {
            return ids;
        }
        List<Integer> classIds = teacherService.queryClasseIdsByTeacherId(teacher.getTeacherId());
        if (classIds != null) {
            ids.addAll(classIds);
        }
        return ids;
    }

    public Set<Integer> advisorClassIds(Teacher teacher) {
        Set<Integer> ids = new HashSet<>();
        if (teacher == null) {
            return ids;
        }
        List<Classe> advisorClasses = classeService.queryAllByTeacherId(teacher.getTeacherId());
        if (advisorClasses != null) {
            for (Classe advisorClass : advisorClasses) {
                ids.add(advisorClass.getClasseId());
            }
        }
        return ids;
    }

    public Set<String> allowedSubjects(Teacher teacher) {
        Set<String> allowed = new HashSet<>();
        if (teacher == null || isAdmin(teacher)) {
            return allowed;
        }
        List<String> subjects = teacherService.querySubjectNamesByTeacherId(teacher.getTeacherId());
        for (String s : subjects) {
            if (s != null && !s.trim().isEmpty()) {
                allowed.add(s.trim());
            }
        }
        return allowed;
    }

    public Set<Integer> allowedSubjectIds(Teacher teacher) {
        Set<Integer> allowed = new HashSet<>();
        if (teacher == null || isAdmin(teacher)) {
            return allowed;
        }
        List<Integer> subjectIds = teacherService.querySubjectIdsByTeacherId(teacher.getTeacherId());
        if (subjectIds != null) {
            allowed.addAll(subjectIds);
        }
        if (teacher.getSubjectId() != null && teacher.getSubjectId() > 0) {
            allowed.add(teacher.getSubjectId());
        }
        return allowed;
    }

    public boolean canAccessQuestion(Teacher teacher, Question question) {
        if (teacher == null || question == null) {
            return false;
        }
        if (isAdmin(teacher)) {
            log.info("canAccessQuestion: admin access, questionId={}", question.getQuestionId());
            return true;
        }

        Integer ownerTeacherId = question.getOwnerTeacherId();
        if (ownerTeacherId != null && ownerTeacherId.equals(teacher.getTeacherId())) {
            log.info("canAccessQuestion: owner match, questionId={}", question.getQuestionId());
            return true;
        }

        String visibility = question.getVisibility();
        if ("public".equals(visibility) || "shared".equals(visibility)) {
            log.info("canAccessQuestion: public access, questionId={}", question.getQuestionId());
            return true;
        }

        if (ownerTeacherId != null) {
            boolean shared = questionMapper.countQuestionSharedWithTeacher(question.getQuestionId(), teacher.getTeacherId()) > 0;
            log.info("canAccessQuestion: shared check, questionId={}, teacherId={}, shared={}", 
                    question.getQuestionId(), teacher.getTeacherId(), shared);
            if (shared) {
                return true;
            }
            log.info("canAccessQuestion: private question denied, questionId={}", question.getQuestionId());
            return false;
        }

        Integer subjectId = question.getSubjectId();
        if (subjectId != null && subjectId > 0) {
            Set<Integer> allowedSubjectIds = allowedSubjectIds(teacher);
            log.info("canAccessQuestion: questionId={}, subjectId={}, allowedSubjectIds={}", 
                    question.getQuestionId(), subjectId, allowedSubjectIds);
            if (allowedSubjectIds.isEmpty()) {
                log.info("canAccessQuestion: no allowed subjects, denying access, questionId={}", question.getQuestionId());
                return false;
            }
            if (!allowedSubjectIds.contains(subjectId)) {
                log.info("canAccessQuestion: subject not allowed, questionId={}", question.getQuestionId());
                return false;
            }
            return true;
        } else {
            Set<String> allowedSubjects = allowedSubjects(teacher);
            log.info("canAccessQuestion: questionId={}, course={}, allowedSubjects={}", 
                    question.getQuestionId(), question.getQuestionCourse(), allowedSubjects);
            if (allowedSubjects.isEmpty()) {
                log.info("canAccessQuestion: no allowed subjects, denying access, questionId={}", question.getQuestionId());
                return false;
            }
            if (!allowedSubjects.contains(question.getQuestionCourse())) {
                log.info("canAccessQuestion: course not allowed, questionId={}", question.getQuestionId());
                return false;
            }
            return true;
        }
    }

    public boolean canEditQuestion(Teacher teacher, Question question) {
        if (teacher == null || question == null) {
            return false;
        }
        if (isAdmin(teacher)) {
            return true;
        }
        Integer ownerTeacherId = question.getOwnerTeacherId();
        if (ownerTeacherId == null) {
            return canAccessQuestion(teacher, question);
        }
        if (ownerTeacherId.equals(teacher.getTeacherId())) {
            return true;
        }
        return questionMapper.countQuestionEditableByTeacher(question.getQuestionId(), teacher.getTeacherId()) > 0;
    }

    public boolean canAccessPaper(Teacher teacher, Paper paper) {
        if (teacher == null || paper == null) {
            return false;
        }
        if (isAdmin(teacher)) {
            return true;
        }

        Integer subjectId = paper.getSubjectId();
        if (subjectId != null && subjectId > 0) {
            Set<Integer> allowedSubjectIds = allowedSubjectIds(teacher);
            if (!allowedSubjectIds.isEmpty() && !allowedSubjectIds.contains(subjectId)) {
                return false;
            }
        } else {
            List<String> courses = paperMapper.queryPaperCoursesByPaperId(paper.getPaperId());
            Set<String> allowedSubjects = allowedSubjects(teacher);
            if (!allowedSubjects.isEmpty()) {
                boolean match = false;
                for (String c : courses) {
                    if (allowedSubjects.contains(c)) {
                        match = true;
                        break;
                    }
                }
                if (!match && !courses.isEmpty()) {
                    return false;
                }
            }
        }

        Integer ownerTeacherId = paper.getOwnerTeacherId();
        if (ownerTeacherId == null) {
            return true;
        }
        if (ownerTeacherId != null && ownerTeacherId.equals(teacher.getTeacherId())) {
            return true;
        }
        return paperMapper.countPaperSharedWithTeacher(paper.getPaperId(), teacher.getTeacherId()) > 0;
    }

    public boolean canEditPaper(Teacher teacher, Paper paper) {
        if (teacher == null || paper == null) {
            return false;
        }
        if (isAdmin(teacher)) {
            return true;
        }
        Integer ownerTeacherId = paper.getOwnerTeacherId();
        if (ownerTeacherId == null) {
            return canAccessPaper(teacher, paper);
        }
        if (ownerTeacherId.equals(teacher.getTeacherId())) {
            return true;
        }
        return paperMapper.countPaperEditableByTeacher(paper.getPaperId(), teacher.getTeacherId()) > 0;
    }

    public List<Paper> filterPapers(Teacher teacher, List<Paper> papers) {
        if (teacher == null) {
            return papers;
        }
        if (isAdmin(teacher)) {
            return papers;
        }
        List<Paper> filtered = new ArrayList<>();
        for (Paper paper : papers) {
            if (canAccessPaper(teacher, paper)) {
                filtered.add(paper);
            }
        }
        return filtered;
    }

    public List<Question> filterQuestions(Teacher teacher, List<Question> questions) {
        log.info("filterQuestions called, teacher={}, teacherId={}, power={}, isAdmin={}, questionsCount={}", 
                teacher != null ? teacher.getTeacherName() : "null",
                teacher != null ? teacher.getTeacherId() : "null",
                teacher != null ? teacher.getPower() : "null",
                teacher != null && isAdmin(teacher),
                questions != null ? questions.size() : 0);
        if (teacher == null) {
            return questions;
        }
        if (isAdmin(teacher)) {
            log.info("Admin user, returning all questions");
            return questions;
        }
        List<Question> filtered = new ArrayList<>();
        for (Question question : questions) {
            if (canAccessQuestion(teacher, question)) {
                filtered.add(question);
            }
        }
        log.info("Non-admin user, filtered questions count={}", filtered.size());
        return filtered;
    }
}
