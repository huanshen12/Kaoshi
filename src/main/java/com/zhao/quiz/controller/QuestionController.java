package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Question;
import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.service.PaperService;
import com.zhao.quiz.service.QuestionService;
import com.zhao.quiz.service.SubjectService;
import com.zhao.quiz.service.TeacherScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/question")
public class QuestionController {
    @Autowired
    private QuestionService questionService;
    @Autowired
    private PaperService paperService;
    @Autowired
    private TeacherScopeService teacherScopeService;
    @Autowired
    private SubjectService subjectService;

    @RequestMapping("/getAllQuestion")
    public String getAllQuestion(Question question,
                                 @RequestParam(defaultValue = "1") int pageNum,
                                 @RequestParam(defaultValue = "4") int pageSize,
                                 Model model,
                                 HttpSession session) {
        List<Question> questionCourses = questionService.queryAllCourse();
        questionCourses.add(new Question("bug", "all"));
        List<Question> questionTypes = questionService.queryAllType();
        questionTypes.add(new Question("k", "bug"));

        String questionCourseBef = question.getQuestionCourse();
        String questionCourseresRes = questionCourseBef == null ? "all" : questionCourseBef;

        String questionTypeBef = question.getQuestionType();
        String questionTypesRes = questionTypeBef == null ? "k" : questionTypeBef;
        String visibilityBef = question.getVisibility();
        String visibilityRes = visibilityBef == null || visibilityBef.trim().isEmpty() ? "all" : visibilityBef;
        if ("shared".equals(visibilityRes)) {
            visibilityRes = "public";
            question.setVisibility("public");
        }

        List<Question> questionids = paperService.queryALlQuestionId();
        List<Integer> quesIds = new ArrayList<>();
        for (Question qid : questionids) {
            quesIds.add(qid.getQuestionId());
        }
        model.addAttribute("quesIds", quesIds);

        List<Question> questions = questionService.getAll(question);
        Teacher teacher = teacherScopeService.currentTeacher(session);
        questions = teacherScopeService.filterQuestions(teacher, questions);
        if (questions == null) {
            questions = Collections.emptyList();
        }
        List<Integer> editableQuestionIds = new ArrayList<>();
        for (Question q : questions) {
            if (teacher == null || teacherScopeService.canEditQuestion(teacher, q)) {
                editableQuestionIds.add(q.getQuestionId());
            }
        }
        Map<String, Object> pageInfo = buildPageInfo(questions, pageNum, pageSize);
        model.addAttribute("questionCourseresRes", questionCourseresRes);
        model.addAttribute("questionTypesRes", questionTypesRes);
        model.addAttribute("visibilityRes", visibilityRes);
        model.addAttribute("questionTypes", questionTypes);
        model.addAttribute("questionCourses", questionCourses);
        model.addAttribute("editableQuestionIds", editableQuestionIds);
        model.addAttribute("pageInfo", pageInfo);
        return "question/questionList";
    }

    @RequestMapping("/toAddQuestion")
    public String toAddQuestion(Model model) {
        List<Question> questionCourses = questionService.queryAllCourse();
        List<Question> questionTypes = questionService.queryAllType();
        List<Subject> subjects = subjectService.getActive();
        model.addAttribute("questionTypes", questionTypes);
        model.addAttribute("questionCourses", questionCourses);
        model.addAttribute("subjects", subjects);
        return "question/questionAdd";
    }

    @RequestMapping("/addQuestion")
    public String addQuestion(Question question, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null) {
            question.setOwnerTeacherId(teacher.getTeacherId());
            if (question.getVisibility() == null || question.getVisibility().trim().isEmpty()) {
                question.setVisibility("private");
            }
        }
        normalizeQuestionVisibility(question);
        if (question.getSubjectId() != null && question.getSubjectId() > 0) {
            Subject subject = subjectService.getById(question.getSubjectId());
            if (subject != null) {
                question.setQuestionCourse(subject.getSubjectName());
            }
        }
        questionService.addQuestion(question);
        return "redirect:/question/getAllQuestion";
    }

    @RequestMapping("/toEditQuestion/{id}")
    public String toEditQuestion(@PathVariable("id") Integer id, Model model, HttpSession session) {
        List<Question> questionCourses = questionService.queryAllCourse();
        List<Question> questionTypes = questionService.queryAllType();
        List<Subject> subjects = subjectService.getActive();
        Question question = questionService.getQuestionById(id);
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null && !teacherScopeService.canEditQuestion(teacher, question)) {
            return "redirect:/question/getAllQuestion";
        }
        model.addAttribute("questionTypes", questionTypes);
        model.addAttribute("questionCourses", questionCourses);
        model.addAttribute("subjects", subjects);
        model.addAttribute("question", question);
        return "question/questionEdit";
    }

    @RequestMapping("/EditQuestion")
    public String EditQuestion(Question question, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Question old = questionService.getQuestionById(question.getQuestionId());
        if (teacher != null && !teacherScopeService.canEditQuestion(teacher, old)) {
            return "redirect:/question/getAllQuestion";
        }
        if (old != null) {
            question.setOwnerTeacherId(old.getOwnerTeacherId());
        }
        normalizeQuestionVisibility(question);
        if (question.getSubjectId() != null && question.getSubjectId() > 0) {
            Subject subject = subjectService.getById(question.getSubjectId());
            if (subject != null) {
                question.setQuestionCourse(subject.getSubjectName());
            }
        }
        questionService.editQuestion(question);
        return "redirect:/question/getAllQuestion";
    }

    private void normalizeQuestionVisibility(Question question) {
        if (question == null) {
            return;
        }
        String visibility = question.getVisibility();
        if (!"public".equals(visibility) && !"private".equals(visibility)) {
            question.setVisibility("private");
        }
    }

    @RequestMapping("/deleteQuestion/{id}")
    public String deleteQuestionById(@PathVariable("id") Integer id, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Question question = questionService.getQuestionById(id);
        if (teacher != null && !teacherScopeService.canEditQuestion(teacher, question)) {
            return "redirect:/question/getAllQuestion";
        }
        questionService.deleteQuestionById(id);
        return "redirect:/question/getAllQuestion";
    }

    private Map<String, Object> buildPageInfo(List<Question> questions, int pageNum, int pageSize) {
        List<Question> safeList = questions == null ? Collections.emptyList() : questions;
        int safePageSize = pageSize <= 0 ? 10 : pageSize;
        int total = safeList.size();
        int pages = total == 0 ? 1 : (int) Math.ceil(total * 1.0 / safePageSize);
        int current = Math.max(1, Math.min(pageNum, pages));

        int start = (current - 1) * safePageSize;
        int end = Math.min(start + safePageSize, total);
        List<Question> pageList = start >= end ? new ArrayList<>() : new ArrayList<>(safeList.subList(start, end));

        List<Integer> navigate = new ArrayList<>();
        int navStart = Math.max(1, current - 2);
        int navEnd = Math.min(pages, navStart + 4);
        navStart = Math.max(1, navEnd - 4);
        for (int i = navStart; i <= navEnd; i++) {
            navigate.add(i);
        }

        Map<String, Object> pageInfo = new HashMap<>();
        pageInfo.put("list", pageList);
        pageInfo.put("pageNum", current);
        pageInfo.put("pageSize", safePageSize);
        pageInfo.put("pages", pages);
        pageInfo.put("total", total);
        pageInfo.put("hasPreviousPage", current > 1);
        pageInfo.put("hasNextPage", current < pages);
        pageInfo.put("navigatepageNums", navigate);
        return pageInfo;
    }
}
