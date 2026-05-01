package com.zhao.quiz.controller;

import com.zhao.quiz.component.ExamMonitorCenter;
import com.zhao.quiz.domain.Exam;
import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.QuestionPaper;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.Student;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.domain.Toscore;
import com.zhao.quiz.service.ClasseService;
import com.zhao.quiz.service.ExamService;
import com.zhao.quiz.service.GradeService;
import com.zhao.quiz.service.PaperService;
import com.zhao.quiz.service.RecordService;
import com.zhao.quiz.service.TeacherScopeService;
import com.zhao.quiz.util.ComboQuestionScorer;
import com.zhao.quiz.util.QuestionScoreHelper;
import com.zhao.quiz.util.RecordAnswerCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/exam")
public class ExamController {
    @Autowired
    private ExamService examService;
    @Autowired
    private PaperService paperService;
    @Autowired
    private RecordService recordService;
    @Autowired
    private ExamMonitorCenter examMonitorCenter;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private TeacherScopeService teacherScopeService;
    @Autowired
    private GradeService gradeService;

    @RequestMapping("/toExam")
    public String toExam(Model model, HttpSession session) {
        Student student = (Student) session.getAttribute("loger");
        List<Exam> exams;
        Set<Integer> submittedExamIds = new HashSet<>();
        if (student != null) {
            exams = examService.getAllByClasseId(student.getClasseId());
            List<Integer> submittedList = recordService.querySubmittedExamIds(student.getStudentId());
            if (submittedList != null) {
                submittedExamIds.addAll(submittedList);
            }
        } else {
            exams = examService.getAll();
        }
        model.addAttribute("Exams", exams);
        model.addAttribute("submittedExamIds", submittedExamIds);
        return "exam/examplan";
    }

    @RequestMapping("/toHist/{id}")
    public String toHist(@PathVariable("id") Integer id, Model model, HttpSession session) {
        Student student = (Student) session.getAttribute("loger");
        Integer targetStudentId = student != null ? student.getStudentId() : id;
        List<Record> records = recordService.queryAllExamById(targetStudentId);
        model.addAttribute("records", records);
        return "exam/histplan";
    }

    @RequestMapping("/toHome")
    public String tohome() {
        return "redirect:/indexprexam";
    }

    @RequestMapping("/toDoExam/{id}")
    public String toDoExam(@PathVariable("id") Integer id, Model model, Integer examId, HttpSession session) {
        Student student = (Student) session.getAttribute("loger");
        if (student == null || examId == null) {
            return "redirect:/foreLogin";
        }

        Exam examById = examService.getExamById(examId);
        if (!isExamValidForPaper(examById, id)) {
            return "redirect:/exam/toExam";
        }
        if (!examService.canStudentAccessExam(examId, student.getClasseId())) {
            return "redirect:/exam/toExam";
        }

        if (examMonitorCenter.hasSubmitted(examId, student.getStudentId())) {
            return "redirect:/exam/toHist/" + student.getStudentId();
        }
        if (recordService.queryCountByStudentAndExam(student.getStudentId(), examId) > 0) {
            return "redirect:/exam/toHist/" + student.getStudentId();
        }

        boolean hasAttempt = examMonitorCenter.hasAttempt(examId, student.getStudentId());
        if (!hasAttempt && !isEntryWindowOpen(examById, new Date())) {
            return "redirect:/exam/toExam";
        }

        List<QuestionPaper> questionPapers = paperService.paperQueryALlQuestionByIdOrderByType(id);
        if (questionPapers == null || questionPapers.isEmpty()) {
            return "redirect:/exam/toExam";
        }

        Paper paperName = paperService.queryPaperNameById(examById.getPaperId());
        examMonitorCenter.onEnter(examById, paperName, student);

        if (!examMonitorCenter.canContinueExam(examId, student.getStudentId())) {
            return "redirect:/exam/toExam";
        }

        long deadlineMs = examMonitorCenter.getDeadlineMs(examId, student.getStudentId());
        model.addAttribute("paperName", paperName);
        model.addAttribute("examById", examById);
        model.addAttribute("questionPapers", questionPapers);
        model.addAttribute("examId", examId);
        model.addAttribute("candidateDeadline", new Date(deadlineMs));
        return "exam/doExam";
    }

    @RequestMapping("/submitExam")
    public String submitExam(Integer paperId, Integer examId,
                             Integer blurCount, Integer visibilityCount, Integer copyCount, Integer pasteCount, Long outFocusMs,
                             HttpServletRequest request, HttpSession session) {
        Student student = (Student) session.getAttribute("loger");
        if (student == null || paperId == null || examId == null) {
            return "redirect:/foreLogin";
        }

        Exam examById = examService.getExamById(examId);
        if (!isExamValidForPaper(examById, paperId)) {
            return "redirect:/exam/toExam";
        }
        if (!examService.canStudentAccessExam(examId, student.getClasseId())) {
            return "redirect:/exam/toExam";
        }

        if (examMonitorCenter.hasSubmitted(examId, student.getStudentId())) {
            return "redirect:/exam/toHist/" + student.getStudentId();
        }

        if (recordService.queryCountByStudentAndExam(student.getStudentId(), examId) > 0) {
            return "redirect:/exam/toHist/" + student.getStudentId();
        }

        List<QuestionPaper> questionPapers = paperService.paperQueryALlQuestionByIdOrderByType(paperId);
        if (questionPapers == null || questionPapers.isEmpty()) {
            return "redirect:/exam/toExam";
        }

        List<String> ans = new ArrayList<>();
        List<String> rightAns = new ArrayList<>();
        for (QuestionPaper qb : questionPapers) {
            String answerValue = "";
            String questionType = qb.getQuestion().getQuestionType();
            String fieldName = "optionsSelect" + qb.getQuestionId();
            if ("c".equals(questionType)) {
                answerValue = ComboQuestionScorer.collectAnswers(qb.getQuestion().getQuestionSubJson(), qb.getQuestionId(), request);
            } else if ("y".equals(questionType)) {
                String[] parameters = request.getParameterValues(fieldName);
                if (parameters != null) {
                    StringBuilder sb = new StringBuilder();
                    for (String s : parameters) {
                        if (s != null && !s.trim().isEmpty()) {
                            sb.append(s.trim());
                        }
                    }
                    answerValue = sb.toString();
                }
            } else {
                String parameter = request.getParameter(fieldName);
                if (parameter != null) {
                    answerValue = parameter.trim();
                }
            }
            ans.add(answerValue);
            rightAns.add(qb.getQuestion().getQuestionOpright() == null ? "" : qb.getQuestion().getQuestionOpright());
        }

        double correctCount = 0.0;
        int score = 0;
        int objectiveCount = 0;
        int manualQuestionCount = 0;
        int totalScore = 0;

        for (int i = 0; i < questionPapers.size(); i++) {
            QuestionPaper qb = questionPapers.get(i);
            String type = qb.getQuestion().getQuestionType();
            int maxScore = QuestionScoreHelper.maxScore(qb);
            totalScore += maxScore;
            if (QuestionScoreHelper.requiresManualGrading(qb)) {
                manualQuestionCount++;
                continue;
            }

            if ("y".equals(type)) {
                if (isMultiAnswerExactlyRight(ans.get(i), rightAns.get(i))) {
                    score += maxScore;
                    correctCount++;
                } else if (isMultiAnswerMissingOnly(ans.get(i), rightAns.get(i))) {
                    score += Math.min(maxScore, Math.max(0, qb.getPaper().getScoreChePartial()));
                }
                objectiveCount++;
            } else if ("x".equals(type) || "z".equals(type)) {
                boolean isRight = ans.get(i).equals(rightAns.get(i));
                if (isRight) {
                    score += maxScore;
                    correctCount++;
                }
                objectiveCount++;
            }
        }

        int bool = recordService.queryBooleanToscore(paperId);
        if (bool == 0) {
            Toscore toscore = new Toscore();
            toscore.setPaperId(paperId);
            toscore.setToscore(totalScore);
            recordService.AddToScore(toscore);
        }

        Paper paper = paperService.queryPaperNameById(paperId);
        if (paper == null) {
            return "redirect:/exam/toExam";
        }

        String answer = RecordAnswerCodec.encode(ans);
        double recordAcc = objectiveCount == 0 ? 0.0 : correctCount / objectiveCount;
        String reviewStatus = manualQuestionCount > 0 ? "pending" : "completed";

        Record record = new Record();
        record.setRecordName(paper.getPaperName());
        record.setStudentId(student.getStudentId());
        record.setExamId(examId);
        record.setPaperId(paperId);
        record.setRecordAnswer(answer);
        record.setRecordAcc(recordAcc);
        record.setRecordScore(score);
        record.setRecordAutoScore(score);
        record.setRecordManualScore(0);
        record.setRecordReviewStatus(reviewStatus);
        examMonitorCenter.onSubmit(examId, student, score, recordAcc, blurCount, visibilityCount, copyCount, pasteCount, outFocusMs);
        try {
            recordService.addRecord(record);
        } catch (DataIntegrityViolationException e) {
            return "redirect:/exam/toHist/" + student.getStudentId();
        }
        return "redirect:/exam/toHist/" + student.getStudentId();
    }

    @ResponseBody
    @RequestMapping("/heartbeat")
    public Map<String, Object> heartbeat(Integer examId, Integer blurCount, Integer visibilityCount,
                                         Integer copyCount, Integer pasteCount, Long outFocusMs,
                                         HttpSession session) {
        Map<String, Object> res = new HashMap<>();
        Student student = (Student) session.getAttribute("loger");
        if (student == null || examId == null) {
            res.put("success", false);
            return res;
        }
        examMonitorCenter.onHeartbeat(examId, student, blurCount, visibilityCount, copyCount, pasteCount, outFocusMs);
        boolean forcedSubmit = (blurCount != null && blurCount > 0) || (visibilityCount != null && visibilityCount > 0);
        res.put("success", true);
        res.put("forceSubmit", forcedSubmit);
        return res;
    }

    @ResponseBody
    @RequestMapping("/dashboardData")
    public Map<String, Object> dashboardData() {
        List<Exam> exams = examService.getAllS();
        return examMonitorCenter.buildDashboard(exams);
    }

    @RequestMapping("/getAllExam")
    public String getAllExam(Model model, HttpSession session) {
        List<Exam> exams = examService.getAllS();
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null && !teacherScopeService.isAdmin(teacher)) {
            Set<Integer> allowedClassIds = teacherScopeService.allowedClassIds(teacher);
            List<Exam> filtered = new ArrayList<>();
            for (Exam exam : exams) {
                List<Integer> examClassIds = examService.queryExamClasseIds(exam.getExamId());
                if (!examClassIds.isEmpty()) {
                    boolean classMatched = false;
                    for (Integer classId : examClassIds) {
                        if (allowedClassIds.contains(classId)) {
                            classMatched = true;
                            break;
                        }
                    }
                    if (!classMatched) {
                        continue;
                    }
                }
                Paper paper = paperService.getPaperById(exam.getPaperId());
                if (paper != null && teacherScopeService.canAccessPaper(teacher, paper)) {
                    filtered.add(exam);
                }
            }
            exams = filtered;
        }
        model.addAttribute("Exams", exams);
        return "exam/backexamlist";
    }

    @RequestMapping("/toAddExam")
    public String toAddExam(Model model, HttpSession session) {
        List<Paper> papers = paperService.getAll();
        List<Exam> templates = examService.getAllS();
        List<Classe> allClasses = classeService.getAll();
        List<Grade> grades = gradeService.getActive();
        Teacher teacher = (Teacher) session.getAttribute("logerd");
        if (teacher != null && !teacherScopeService.isAdmin(teacher)) {
            Set<Integer> allowed = teacherScopeService.allowedClassIds(teacher);
            List<Paper> editablePapers = new ArrayList<>();
            for (Paper paper : papers) {
                if (teacherScopeService.canEditPaper(teacher, paper)) {
                    editablePapers.add(paper);
                }
            }
            papers = editablePapers;

            List<Exam> usableTemplates = new ArrayList<>();
            for (Exam template : templates) {
                if (canUseExamTemplate(teacher, template, allowed)) {
                    usableTemplates.add(template);
                }
            }
            templates = usableTemplates;

            List<Classe> filtered = new ArrayList<>();
            for (Classe classe : allClasses) {
                if (allowed.contains(classe.getClasseId())) {
                    filtered.add(classe);
                }
            }
            allClasses = filtered;
        }
        templates.sort(Comparator.comparingInt(Exam::getExamId).reversed());
        model.addAttribute("papers", papers);
        model.addAttribute("templateExams", templates);
        model.addAttribute("allClasses", allClasses);
        model.addAttribute("grades", grades);
        return "exam/AddExam";
    }

    private boolean canUseExamTemplate(Teacher teacher, Exam template, Set<Integer> allowedClassIds) {
        if (teacher == null || template == null) {
            return false;
        }
        Paper paper = paperService.getPaperById(template.getPaperId());
        if (paper == null || !teacherScopeService.canEditPaper(teacher, paper)) {
            return false;
        }
        List<Integer> templateClassIds = examService.queryExamClasseIds(template.getExamId());
        if (templateClassIds == null || templateClassIds.isEmpty()) {
            return false;
        }
        for (Integer classId : templateClassIds) {
            if (classId == null || !allowedClassIds.contains(classId)) {
                return false;
            }
        }
        return true;
    }

    @RequestMapping("/addExam")
    public String addExam(Exam exam, String examBegins, String examEnds, Integer[] classIds, HttpSession session) throws ParseException {
        String t1 = examBegins.replace("T", " ");
        String t2 = examEnds.replace("T", " ");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        Date begin = sdf.parse(t1);
        Date end = sdf.parse(t2);
        if (!end.after(begin)) {
            return "redirect:/exam/toAddExam";
        }
        Integer durationMinutes = exam.getExamDurationMinutes();
        if (durationMinutes == null || durationMinutes <= 0) {
            return "redirect:/exam/toAddExam";
        }
        exam.setExamBegin(begin);
        exam.setExamEnd(end);
        if (classIds == null || classIds.length == 0) {
            return "redirect:/exam/toAddExam";
        }
        Teacher teacher = (Teacher) session.getAttribute("logerd");
        if (teacher != null && !teacherScopeService.isAdmin(teacher)) {
            Set<Integer> allowed = teacherScopeService.allowedClassIds(teacher);
            for (Integer classId : classIds) {
                if (!allowed.contains(classId)) {
                    return "redirect:/exam/toAddExam";
                }
            }
        }

        if (teacher != null && !teacherScopeService.isAdmin(teacher)) {
            Paper selectedPaper = paperService.getPaperById(exam.getPaperId());
            if (selectedPaper == null || !teacherScopeService.canEditPaper(teacher, selectedPaper)) {
                return "redirect:/exam/toAddExam";
            }
        }
        if (teacher != null) {
            exam.setOwnerTeacherId(teacher.getTeacherId());
        }
        examService.AddExam(exam);
        examService.saveExamClasseBinding(exam.getExamId(), Arrays.asList(classIds));
        return "redirect:/exam/getAllExam";
    }

    @RequestMapping("/createFromTemplate")
    public String createFromTemplate(Integer templateExamId, Integer daysShift, HttpSession session) {
        if (templateExamId == null) {
            return "redirect:/exam/toAddExam";
        }
        Exam template = examService.getExamById(templateExamId);
        if (template == null || template.getExamBegin() == null || template.getExamEnd() == null) {
            return "redirect:/exam/toAddExam";
        }
        List<Integer> templateClassIds = examService.queryExamClasseIds(templateExamId);
        Teacher teacher = (Teacher) session.getAttribute("logerd");
        if (teacher != null && !teacherScopeService.isAdmin(teacher)) {
            Set<Integer> allowed = teacherScopeService.allowedClassIds(teacher);
            if (templateClassIds.isEmpty()) {
                return "redirect:/exam/toAddExam";
            }
            for (Integer classeId : templateClassIds) {
                if (!allowed.contains(classeId)) {
                    return "redirect:/exam/toAddExam";
                }
            }
            Paper selectedPaper = paperService.getPaperById(template.getPaperId());
            if (selectedPaper == null || !teacherScopeService.canEditPaper(teacher, selectedPaper)) {
                return "redirect:/exam/toAddExam";
            }
        }
        if (teacher != null && !teacherScopeService.isAdmin(teacher)) {
            Integer ownerTeacherId = template.getOwnerTeacherId();
            if (ownerTeacherId != null && !ownerTeacherId.equals(teacher.getTeacherId())) {
                return "redirect:/exam/toAddExam";
            }
        }
        int shiftDays = daysShift == null ? 7 : daysShift;
        long shiftMs = shiftDays * 24L * 60L * 60L * 1000L;
        Exam exam = new Exam();
        exam.setPaperId(template.getPaperId());
        if (teacher != null) {
            exam.setOwnerTeacherId(teacher.getTeacherId());
        } else {
            exam.setOwnerTeacherId(template.getOwnerTeacherId());
        }
        exam.setExamBegin(new Date(template.getExamBegin().getTime() + shiftMs));
        exam.setExamEnd(new Date(template.getExamEnd().getTime() + shiftMs));
        Integer durationMinutes = template.getExamDurationMinutes();
        if (durationMinutes == null || durationMinutes <= 0) {
            long fallback = template.getExamEnd().getTime() - template.getExamBegin().getTime();
            durationMinutes = (int) Math.max(1L, fallback / (60L * 1000L));
        }
        exam.setExamDurationMinutes(durationMinutes);
        examService.AddExam(exam);
        examService.saveExamClasseBinding(exam.getExamId(), templateClassIds);
        return "redirect:/exam/getAllExam";
    }

    @RequestMapping("/deleteExam/{id}")
    public String toEditExam(@PathVariable("id") Integer id, Model model) {
        examService.deleteById(id);
        return "redirect:/exam/getAllExam";
    }

    private boolean isExamValidForPaper(Exam exam, Integer paperId) {
        return exam != null && Integer.valueOf(exam.getPaperId()).equals(paperId);
    }

    private boolean isEntryWindowOpen(Exam exam, Date now) {
        return exam != null
                && exam.getExamBegin() != null
                && exam.getExamEnd() != null
                && !now.before(exam.getExamBegin())
                && !now.after(exam.getExamEnd());
    }

    private boolean isMultiAnswerExactlyRight(String studentAnswer, String rightAnswer) {
        Set<Character> studentOptions = normalizeMultiAnswer(studentAnswer);
        Set<Character> rightOptions = normalizeMultiAnswer(rightAnswer);
        return !rightOptions.isEmpty() && studentOptions.equals(rightOptions);
    }

    private boolean isMultiAnswerMissingOnly(String studentAnswer, String rightAnswer) {
        Set<Character> studentOptions = normalizeMultiAnswer(studentAnswer);
        Set<Character> rightOptions = normalizeMultiAnswer(rightAnswer);
        return !studentOptions.isEmpty()
                && !rightOptions.isEmpty()
                && rightOptions.containsAll(studentOptions)
                && !studentOptions.equals(rightOptions);
    }

    private Set<Character> normalizeMultiAnswer(String answer) {
        Set<Character> options = new HashSet<>();
        if (answer == null) {
            return options;
        }
        String normalized = answer.trim().toUpperCase();
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch >= 'A' && ch <= 'Z') {
                options.add(ch);
            }
        }
        return options;
    }
}
