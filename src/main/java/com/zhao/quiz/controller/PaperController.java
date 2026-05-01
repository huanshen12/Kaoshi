package com.zhao.quiz.controller;

import com.zhao.quiz.domain.*;
import com.zhao.quiz.service.ClasseService;
import com.zhao.quiz.service.PaperService;
import com.zhao.quiz.service.QuestionService;
import com.zhao.quiz.service.SubjectService;
import com.zhao.quiz.service.TeacherService;
import com.zhao.quiz.service.TeacherScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpSession;
import java.util.*;

@Controller
@RequestMapping("/paper")
public class PaperController {
    @Autowired
    private PaperService paperService;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private QuestionService questionService;
    @Autowired
    private TeacherScopeService teacherScopeService;
    @Autowired
    private TeacherService teacherService;
    @Autowired
    private SubjectService subjectService;

    @RequestMapping("/getAllPaper")
    public String getAllPaper(Model model, HttpSession session) {
        List<Paper> papers = paperService.getAll();
        Teacher teacher = teacherScopeService.currentTeacher(session);
        papers = teacherScopeService.filterPapers(teacher, papers);
        Set<Integer> editablePaperIds = new HashSet<>();
        Set<Integer> ownerPaperIds = new HashSet<>();
        Set<Integer> deletablePaperIds = new HashSet<>();
        Set<Integer> paperInfoEditableIds = new HashSet<>();
        Map<Integer, String> paperPermissionLabels = new HashMap<>();
        if (papers != null) {
            for (Paper paper : papers) {
                if (teacherScopeService.canEditPaper(teacher, paper)) {
                    editablePaperIds.add(paper.getPaperId());
                }
                if (isOwnerOrAdmin(teacher, paper)) {
                    ownerPaperIds.add(paper.getPaperId());
                    paperInfoEditableIds.add(paper.getPaperId());
                }
                if (canOwnerDelete(teacher, paper)) {
                    deletablePaperIds.add(paper.getPaperId());
                }
                paperPermissionLabels.put(paper.getPaperId(), paperPermissionLabel(teacher, paper));
            }
        }
        model.addAttribute("papers", papers);
        model.addAttribute("editablePaperIds", editablePaperIds);
        model.addAttribute("ownerPaperIds", ownerPaperIds);
        model.addAttribute("deletablePaperIds", deletablePaperIds);
        model.addAttribute("paperInfoEditableIds", paperInfoEditableIds);
        model.addAttribute("paperPermissionLabels", paperPermissionLabels);
        return "paper/paperList";
    }

    @RequestMapping("/toAddPaper")
    public String toAddPaper(Model model) {
        List<Subject> subjects = subjectService.getActive();
        model.addAttribute("subjects", subjects);
        return "paper/paperAdd";
    }

    @RequestMapping("/addPaper")
    public String addPaper(Paper paper, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null) {
            paper.setOwnerTeacherId(teacher.getTeacherId());
            if (paper.getVisibility() == null || paper.getVisibility().trim().isEmpty()) {
                paper.setVisibility("private");
            }
        }
        paperService.addPaper(paper);
        return "redirect:/paper/getAllPaper";
    }

    @RequestMapping("/toEditPaper/{id}")
    public String toEditPaper(@PathVariable("id") Integer id, Model model, HttpSession session) {
        Paper paper = paperService.getPaperById(id);
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null && !teacherScopeService.canEditPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }
        List<Subject> subjects = subjectService.getActive();
        model.addAttribute("subjects", subjects);
        model.addAttribute("paper", paper);
        return "paper/paperEdit";
    }

    @RequestMapping("/EditPaper")
    public String toEditPaper(Paper paper, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper old = paperService.getPaperById(paper.getPaperId());
        if (teacher != null && !teacherScopeService.canEditPaper(teacher, old)) {
            return "redirect:/paper/getAllPaper";
        }
        if (old != null) {
            paper.setOwnerTeacherId(old.getOwnerTeacherId());
        }
        paperService.editPaper(paper);
        return "redirect:/paper/getAllPaper";
    }

    @RequestMapping("/deletePaper/{id}")
    public String deletePaperById(@PathVariable("id") Integer id, Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(id);
        if (teacher != null && !canOwnerDelete(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }
        paperService.deletePaperById(id);
        return "redirect:/paper/getAllPaper";
    }

    @RequestMapping("/toManagerQuestion/{id}")
    public String toManagerQuestion(@PathVariable("id") Integer id, Model model, HttpSession session) {
        Paper paper = paperService.getPaperById(id);
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null && !teacherScopeService.canAccessPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }
        List<QuestionPaper> questionPapers = paperService.paperQueryALlQuestionById(id);
        model.addAttribute("papid", id);
        Paper paperName = paperService.queryPaperNameById(id);
        model.addAttribute("paperName", paperName.getPaperName());
        model.addAttribute("questionPapers", questionPapers);
        model.addAttribute("canEdit", teacherScopeService.canEditPaper(teacher, paper));
        model.addAttribute("permissionLabel", paperPermissionLabel(teacher, paper));
        return "paper/ManagerQuestion";
    }

    @RequestMapping("/toAddQuestion/{id}")
    public String getAllQuestion(@PathVariable("id") Integer paperId, Question question, @RequestParam(defaultValue = "1") int pageNum,
                                 @RequestParam(defaultValue = "4") int pageSize,
                                 Model model,
                                 HttpSession session) {
        Paper paper = paperService.getPaperById(paperId);
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null && !teacherScopeService.canEditPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }

        List<Question> questionCourses = questionService.queryAllCourse();
        questionCourses.add(new Question("bug", "all"));
        List<Question> questionTypes = questionService.queryAllType();
        questionTypes.add(new Question("k", "bug"));
        String questionCourseBef = question.getQuestionCourse();
        String questionCourseresRes = questionCourseBef == null ? "all" : questionCourseBef;
        String questionTypeBef = question.getQuestionType();
        String questionTypesRes = questionTypeBef == null ? "k" : questionTypeBef;

        List<Question> questionids = paperService.queryALlQuestionIdInPaperById(paperId);
        List<Integer> quesds = new ArrayList<>();
        if (questionids != null) {
            for (Question qid : questionids) {
                quesds.add(qid.getQuestionId());
            }
        }
        model.addAttribute("quesds", quesds);

        List<Question> questions = questionService.getAll(question);
        questions = teacherScopeService.filterQuestions(teacher, questions);
        Map<String, Object> pageInfo = buildQuestionPageInfo(questions, pageNum, pageSize);
        Paper paperName = paperService.queryPaperNameById(paperId);
        model.addAttribute("paperName", paperName.getPaperName());
        model.addAttribute("questionCourseresRes", questionCourseresRes);
        model.addAttribute("questionTypesRes", questionTypesRes);
        model.addAttribute("questionTypes", questionTypes);
        model.addAttribute("questionCourses", questionCourses);
        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("paperId", paperId);
        return "paper/AddQuestion";
    }

    @RequestMapping("/AddQuestion")
    public String AddQuestion(Integer paperId, Integer quesId, Integer pageNum, String questionCourse, String questionType, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(paperId);
        Question question = questionService.getQuestionById(quesId);
        if (teacher != null && (!teacherScopeService.canEditPaper(teacher, paper) || !teacherScopeService.canAccessQuestion(teacher, question))) {
            return "redirect:/paper/getAllPaper";
        }
        QuestionPaper questionPaper = new QuestionPaper(quesId, paperId);
        paperService.AddQuestionToPaperById(questionPaper);
        return "redirect:/paper/toAddQuestion/" + paperId + "?pageNum=" + pageNum + "&questionCourse=" + questionCourse + "&questionType=" + questionType;
    }

    @RequestMapping("/detachQuestion")
    public String detachQuestion(Integer qpId, Integer paperId, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(paperId);
        if (teacher != null && !teacherScopeService.canEditPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }
        paperService.detachQuestionById(qpId);
        return "redirect:/paper/toManagerQuestion/" + paperId;
    }

    @RequestMapping("/toRandomQuestion/{id}")
    public String toRandomQuestion(@PathVariable("id") Integer papid, Question question, Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(papid);
        if (teacher != null && !teacherScopeService.canEditPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }

        List<Question> questionCourses = questionService.queryAllCourse();
        questionCourses.add(new Question("bug", "all"));
        int TotalQuestionNums = questionService.queryAllQuestionNums();
        List<Map> maps = questionService.queryNumOfQuestionType();
        List<String> course = new ArrayList<>();
        List<Integer> count = new ArrayList<>();
        for (Map map : maps) {
            for (Object key : map.keySet()) {
                if (map.get(key) instanceof String) {
                    course.add(map.get(key).toString());
                } else {
                    count.add(Integer.parseInt(map.get(key).toString()));
                }
            }
        }
        Paper paperName = paperService.queryPaperNameById(papid);
        model.addAttribute("paperName", paperName.getPaperName());
        model.addAttribute("count", count);
        model.addAttribute("course", course);
        model.addAttribute("TotalQuestionNums", TotalQuestionNums);
        model.addAttribute("paperId", papid);
        model.addAttribute("questionCourses", questionCourses);
        return "paper/RandomQuestion";
    }

    @RequestMapping("/RandomADDQuestion/{id}")
    public String RandomADDQuestion(@PathVariable("id") Integer papid,
                                    String questionCourse,
                                    Integer singleCount,
                                    Integer multiCount,
                                    Integer judgeCount,
                                    Integer subjectiveCount,
                                    Integer comboCount,
                                    HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(papid);
        if (teacher != null && !teacherScopeService.canEditPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }

        List<QuestionPaper> questionPapers = new ArrayList<>();
        addRandomQuestionsByType(questionPapers, papid, questionCourse, "x", singleCount, teacher);
        addRandomQuestionsByType(questionPapers, papid, questionCourse, "y", multiCount, teacher);
        addRandomQuestionsByType(questionPapers, papid, questionCourse, "z", judgeCount, teacher);
        addRandomQuestionsByType(questionPapers, papid, questionCourse, "s", subjectiveCount, teacher);
        addRandomQuestionsByType(questionPapers, papid, questionCourse, "c", comboCount, teacher);
        if (!questionPapers.isEmpty()) {
            questionService.AddAllQues(questionPapers);
        }
        return "redirect:/paper/toManagerQuestion/" + papid;
    }

    @RequestMapping("/deleteAllQues/{id}")
    public String deleteAllQues(@PathVariable("id") Integer papid, Integer[] ques, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(papid);
        if (teacher != null && !teacherScopeService.canEditPaper(teacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }
        if (ques == null || ques.length == 0) {
            return "redirect:/paper/toManagerQuestion/" + papid;
        }
        questionService.queryIdByPapQue(ques);
        return "redirect:/paper/toManagerQuestion/" + papid;
    }

    @RequestMapping("/toShare/{id}")
    public String toShare(@PathVariable("id") Integer paperId, Model model, HttpSession session) {
        Teacher loginTeacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(paperId);
        if (loginTeacher == null || paper == null || !canOwnerDelete(loginTeacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }

        List<String> paperCourses = paperService.queryPaperCoursesByPaperId(paperId);
        Set<String> paperCourseSet = new HashSet<>();
        if (paperCourses != null) {
            for (String course : paperCourses) {
                if (course != null && !course.trim().isEmpty()) {
                    paperCourseSet.add(course.trim());
                }
            }
        }

        List<Teacher> allTeachers = teacherService.getAll();
        List<Map<String, Object>> teacherRows = new ArrayList<>();
        for (Teacher teacher : allTeachers) {
            if (teacher.getTeacherId() == null
                    || teacher.getTeacherId().equals(loginTeacher.getTeacherId())
                    || teacherScopeService.isAdmin(teacher)) {
                continue;
            }
            List<String> subjects = teacherService.querySubjectNamesByTeacherId(teacher.getTeacherId());
            if (!paperCourseSet.isEmpty() && subjects != null && !subjects.isEmpty()) {
                boolean hit = false;
                for (String s : subjects) {
                    if (paperCourseSet.contains(s)) {
                        hit = true;
                        break;
                    }
                }
                if (!hit) {
                    continue;
                }
            }
            Map<String, Object> row = new HashMap<>();
            row.put("teacher", teacher);
            row.put("subjects", subjects == null ? "" : String.join("、", subjects));
            teacherRows.add(row);
        }

        List<Map<String, Object>> sharedRows = paperService.queryPaperShareByPaperId(paperId);
        Set<Integer> selectedTeacherIds = new HashSet<>();
        Set<Integer> editableTeacherIds = new HashSet<>();
        if (sharedRows != null) {
            for (Map<String, Object> row : sharedRows) {
                Integer tid = toInt(row.get("teacherId"));
                if (tid == null) {
                    continue;
                }
                Teacher sharedTeacher = teacherService.getTeacherById(tid);
                if (sharedTeacher == null || teacherScopeService.isAdmin(sharedTeacher) || tid.equals(loginTeacher.getTeacherId())) {
                    continue;
                }
                selectedTeacherIds.add(tid);
                Integer canEdit = toInt(row.get("canEdit"));
                if (canEdit != null && canEdit == 1) {
                    editableTeacherIds.add(tid);
                }
            }
        }

        model.addAttribute("paper", paper);
        model.addAttribute("paperCoursesText", paperCourseSet.isEmpty() ? "未配置科目" : String.join("、", paperCourseSet));
        model.addAttribute("teacherRows", teacherRows);
        model.addAttribute("selectedTeacherIds", selectedTeacherIds);
        model.addAttribute("editableTeacherIds", editableTeacherIds);
        return "paper/paperShare";
    }

    @RequestMapping("/saveShare")
    public String saveShare(Integer paperId, Integer[] teacherIds, Integer[] editableTeacherIds, HttpSession session) {
        Teacher loginTeacher = teacherScopeService.currentTeacher(session);
        Paper paper = paperService.getPaperById(paperId);
        if (loginTeacher == null || paper == null || !canOwnerDelete(loginTeacher, paper)) {
            return "redirect:/paper/getAllPaper";
        }

        List<Integer> selected = new ArrayList<>();
        if (teacherIds != null) {
            for (Integer teacherId : teacherIds) {
                if (teacherId == null || teacherId.equals(loginTeacher.getTeacherId())) {
                    continue;
                }
                Teacher sharedTeacher = teacherService.getTeacherById(teacherId);
                if (sharedTeacher == null || teacherScopeService.isAdmin(sharedTeacher)) {
                    continue;
                }
                selected.add(teacherId);
            }
        }
        Set<Integer> editable = new HashSet<>();
        if (editableTeacherIds != null) {
            editable.addAll(Arrays.asList(editableTeacherIds));
        }
        paperService.savePaperShare(paperId, selected, editable);
        return "redirect:/paper/getAllPaper";
    }

    private Integer toInt(Object value) {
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

    private boolean canOwnerDelete(Teacher teacher, Paper paper) {
        if (teacher == null || paper == null) {
            return false;
        }
        if (teacherScopeService.isAdmin(teacher)) {
            return true;
        }
        return paper.getOwnerTeacherId() == null || paper.getOwnerTeacherId().equals(teacher.getTeacherId());
    }

    private boolean isOwnerOrAdmin(Teacher teacher, Paper paper) {
        if (teacher == null || paper == null) {
            return false;
        }
        if (teacherScopeService.isAdmin(teacher)) {
            return true;
        }
        return paper.getOwnerTeacherId() == null || paper.getOwnerTeacherId().equals(teacher.getTeacherId());
    }

    private String paperPermissionLabel(Teacher teacher, Paper paper) {
        if (teacher == null || paper == null) {
            return "无权限";
        }
        if (teacherScopeService.isAdmin(teacher)) {
            return hasPaperShares(paper.getPaperId()) ? "共享中" : "私有";
        }
        if (paper.getOwnerTeacherId() == null || paper.getOwnerTeacherId().equals(teacher.getTeacherId())) {
            return hasPaperShares(paper.getPaperId()) ? "共享中" : "私有";
        }
        if (teacherScopeService.canEditPaper(teacher, paper)) {
            return "可编辑";
        }
        if (teacherScopeService.canAccessPaper(teacher, paper)) {
            return "可查看";
        }
        return "无权限";
    }

    private boolean hasPaperShares(Integer paperId) {
        List<Map<String, Object>> shares = paperService.queryPaperShareByPaperId(paperId);
        return shares != null && !shares.isEmpty();
    }

    private void addRandomQuestionsByType(List<QuestionPaper> questionPapers,
                                          Integer paperId,
                                          String questionCourse,
                                          String questionType,
                                          Integer requestedCount,
                                          Teacher teacher) {
        int count = requestedCount == null ? 0 : Math.max(0, requestedCount);
        if (count == 0) {
            return;
        }
        PapIdQuesCourse papIdQuesCourse = new PapIdQuesCourse(paperId, questionCourse, questionType);
        List<Question> candidates = questionService.queryAllQueIdNotInPaperById(papIdQuesCourse);
        candidates = teacherScopeService.filterQuestions(teacher, candidates);
        List<Integer> ids = new ArrayList<>();
        if (candidates != null) {
            for (Question question : candidates) {
                ids.add(question.getQuestionId());
            }
        }
        Collections.shuffle(ids);
        int size = Math.min(count, ids.size());
        for (int i = 0; i < size; i++) {
            questionPapers.add(new QuestionPaper(ids.get(i), paperId));
        }
    }

    private Map<String, Object> buildQuestionPageInfo(List<Question> questions, int pageNum, int pageSize) {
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
