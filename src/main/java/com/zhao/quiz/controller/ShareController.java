package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.Question;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.mapper.PaperMapper;
import com.zhao.quiz.mapper.QuestionMapper;
import com.zhao.quiz.service.PaperService;
import com.zhao.quiz.service.QuestionService;
import com.zhao.quiz.service.TeacherScopeService;
import com.zhao.quiz.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/share")
public class ShareController {

    @Autowired
    private QuestionService questionService;
    @Autowired
    private PaperService paperService;
    @Autowired
    private TeacherService teacherService;
    @Autowired
    private TeacherScopeService teacherScopeService;
    @Autowired
    private QuestionMapper questionMapper;
    @Autowired
    private PaperMapper paperMapper;

    @RequestMapping("/question/{id}")
    public String questionSharePage(@PathVariable("id") Integer questionId, Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Question question = questionService.getQuestionById(questionId);
        if (question == null) {
            return "redirect:/question/getAllQuestion";
        }
        if (!teacherScopeService.canAccessQuestion(teacher, question)) {
            return "redirect:/question/getAllQuestion";
        }
        boolean isOwner = question.getOwnerTeacherId() != null && question.getOwnerTeacherId().equals(teacher.getTeacherId());
        if (!isOwner && !teacherScopeService.isAdmin(teacher)) {
            return "redirect:/question/getAllQuestion";
        }
        List<Map<String, Object>> shares = questionMapper.queryQuestionShareByQuestionId(questionId);
        List<Teacher> allTeachers = teacherService.getAll();
        shares = filterShareRows(shares, teacher.getTeacherId());
        allTeachers = filterShareableTeachers(allTeachers, teacher.getTeacherId());
        model.addAttribute("question", question);
        model.addAttribute("shares", shares);
        model.addAttribute("allTeachers", allTeachers);
        model.addAttribute("isOwner", isOwner || teacherScopeService.isAdmin(teacher));
        return "share/questionShare";
    }

    @RequestMapping("/question/save")
    @ResponseBody
    public Map<String, Object> saveQuestionShare(Integer questionId, Integer[] teacherIds, Integer[] canEdits, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Question question = questionService.getQuestionById(questionId);
        if (question == null) {
            result.put("success", false);
            result.put("message", "试题不存在");
            return result;
        }
        boolean isOwner = question.getOwnerTeacherId() != null && question.getOwnerTeacherId().equals(teacher.getTeacherId());
        if (!isOwner && !teacherScopeService.isAdmin(teacher)) {
            result.put("success", false);
            result.put("message", "无权限操作");
            return result;
        }
        questionMapper.clearQuestionShare(questionId);
        if (teacherIds != null) {
            for (int i = 0; i < teacherIds.length; i++) {
                Integer tid = teacherIds[i];
                Integer canEdit = (canEdits != null && canEdits.length > i) ? canEdits[i] : 0;
                if (isShareableTeacher(tid, teacher.getTeacherId())) {
                    questionMapper.addQuestionShare(questionId, tid, canEdit);
                }
            }
        }
        result.put("success", true);
        return result;
    }

    @RequestMapping("/paper/{id}")
    public String paperSharePage(@PathVariable("id") Integer paperId, Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(paperId);
        if (paper == null) {
            return "redirect:/paper/getAllPaper";
        }
        if (!teacherScopeService.canAccessPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }
        boolean isOwner = paper.getOwnerTeacherId() != null && paper.getOwnerTeacherId().equals(teacher.getTeacherId());
        if (!isOwner && !teacherScopeService.isAdmin(teacher)) {
            return "redirect:/paper/getAllPaper";
        }
        List<Map<String, Object>> shares = paperMapper.queryPaperShareByPaperId(paperId);
        List<Teacher> allTeachers = teacherService.getAll();
        shares = filterShareRows(shares, teacher.getTeacherId());
        allTeachers = filterShareableTeachers(allTeachers, teacher.getTeacherId());
        model.addAttribute("paper", paper);
        model.addAttribute("shares", shares);
        model.addAttribute("allTeachers", allTeachers);
        model.addAttribute("isOwner", isOwner || teacherScopeService.isAdmin(teacher));
        return "share/paperShare";
    }

    @RequestMapping("/paper/save")
    @ResponseBody
    public Map<String, Object> savePaperShare(Integer paperId, String shareRules, Integer[] teacherIds, Integer[] canEdits, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(paperId);
        if (paper == null) {
            result.put("success", false);
            result.put("message", "试卷不存在");
            return result;
        }
        boolean isOwner = paper.getOwnerTeacherId() != null && paper.getOwnerTeacherId().equals(teacher.getTeacherId());
        if (!isOwner && !teacherScopeService.isAdmin(teacher)) {
            result.put("success", false);
            result.put("message", "无权限操作");
            return result;
        }
        paperMapper.clearPaperShare(paperId);
        if (shareRules != null && !shareRules.trim().isEmpty()) {
            String[] rules = shareRules.split(",");
            for (String rule : rules) {
                if (rule == null || rule.trim().isEmpty()) {
                    continue;
                }
                String[] parts = rule.split(":");
                if (parts.length == 0) {
                    continue;
                }
                Integer tid = parseInt(parts[0]);
                Integer canEdit = parts.length > 1 && "1".equals(parts[1]) ? 1 : 0;
                if (isShareableTeacher(tid, teacher.getTeacherId())) {
                    paperMapper.addPaperShare(paperId, tid, canEdit);
                }
            }
        } else if (teacherIds != null) {
            for (int i = 0; i < teacherIds.length; i++) {
                Integer tid = teacherIds[i];
                Integer canEdit = (canEdits != null && canEdits.length > i) ? canEdits[i] : 0;
                if (isShareableTeacher(tid, teacher.getTeacherId())) {
                    paperMapper.addPaperShare(paperId, tid, canEdit);
                }
            }
        }
        result.put("success", true);
        return result;
    }

    private List<Teacher> filterShareableTeachers(List<Teacher> teachers, Integer currentTeacherId) {
        List<Teacher> filtered = new ArrayList<>();
        if (teachers == null) {
            return filtered;
        }
        for (Teacher teacher : teachers) {
            if (teacher == null || !isShareableTeacher(teacher.getTeacherId(), currentTeacherId)) {
                continue;
            }
            filtered.add(teacher);
        }
        return filtered;
    }

    private List<Map<String, Object>> filterShareRows(List<Map<String, Object>> shares, Integer currentTeacherId) {
        List<Map<String, Object>> filtered = new ArrayList<>();
        if (shares == null) {
            return filtered;
        }
        for (Map<String, Object> share : shares) {
            Integer teacherId = parseInt(share.get("teacherId"));
            if (isShareableTeacher(teacherId, currentTeacherId)) {
                filtered.add(share);
            }
        }
        return filtered;
    }

    private boolean isShareableTeacher(Integer teacherId, Integer currentTeacherId) {
        if (teacherId == null || teacherId.equals(currentTeacherId)) {
            return false;
        }
        Teacher target = teacherService.getTeacherById(teacherId);
        return target != null && !teacherScopeService.isAdmin(target);
    }

    private Integer parseInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }
}
