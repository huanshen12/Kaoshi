package com.zhao.quiz.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Exam;
import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.GradingQuestion;
import com.zhao.quiz.domain.GradingRecord;
import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.QuestionPaper;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.domain.RecordQuestionScore;
import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.service.ClasseService;
import com.zhao.quiz.service.ExamService;
import com.zhao.quiz.service.GradeService;
import com.zhao.quiz.service.PaperService;
import com.zhao.quiz.service.RecordService;
import com.zhao.quiz.service.SubjectService;
import com.zhao.quiz.service.TeacherScopeService;
import com.zhao.quiz.util.QuestionScoreHelper;
import com.zhao.quiz.util.RecordAnswerCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/grading")
public class GradingController {

    private static final ObjectMapper mapper = new ObjectMapper();

    @Autowired
    private RecordService recordService;
    @Autowired
    private PaperService paperService;
    @Autowired
    private ExamService examService;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private GradeService gradeService;
    @Autowired
    private SubjectService subjectService;
    @Autowired
    private TeacherScopeService teacherScopeService;

    @RequestMapping("/list")
    public String list(Integer gradeId, Integer classeId, Integer subjectId, Integer examId, Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher == null) {
            return "redirect:/backLogin";
        }
        Integer ownerTeacherId = teacherScopeService.isAdmin(teacher) ? null : teacher.getTeacherId();
        List<GradingRecord> records = recordService.queryGradingRecords(normalize(gradeId), normalize(classeId),
                normalize(subjectId), normalize(examId), ownerTeacherId);

        model.addAttribute("records", records);
        model.addAttribute("grades", gradeService.getActive());
        model.addAttribute("classes", filterClasses(teacher));
        model.addAttribute("subjects", filterSubjects(teacher));
        model.addAttribute("exams", filterExams(teacher));
        model.addAttribute("gradeId", normalize(gradeId));
        model.addAttribute("classeId", normalize(classeId));
        model.addAttribute("subjectId", normalize(subjectId));
        model.addAttribute("examId", normalize(examId));
        return "grading/gradingList";
    }

    @RequestMapping("/review/{recordId}")
    public String review(@PathVariable("recordId") Integer recordId, Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher == null) {
            return "redirect:/backLogin";
        }
        if (!canReviewRecord(teacher, recordId)) {
            return "redirect:/grading/list";
        }

        Record record = recordService.queryRecordById(recordId);
        if (record == null) {
            return "redirect:/grading/list";
        }
        Paper paper = paperService.queryPaperNameById(record.getPaperId());
        Exam exam = record.getExamId() == null ? null : examService.getExamById(record.getExamId());
        List<QuestionPaper> questionPapers = paperService.paperQueryALlQuestionByIdOrderByType(record.getPaperId());
        List<String> answers = RecordAnswerCodec.decodeAndPad(record.getRecordAnswer(), questionPapers == null ? 0 : questionPapers.size());
        List<RecordQuestionScore> savedScores = recordService.queryQuestionScoresByRecordId(recordId);
        Map<Integer, RecordQuestionScore> scoreMap = toScoreMap(savedScores);

        List<GradingQuestion> questions = buildQuestions(questionPapers, answers, scoreMap);
        model.addAttribute("record", record);
        model.addAttribute("paper", paper);
        model.addAttribute("exam", exam);
        model.addAttribute("questions", questions);
        model.addAttribute("manualQuestions", collectManualQuestions(questions));
        model.addAttribute("autoScore", safe(record.getRecordAutoScore(), record.getRecordScore()));
        model.addAttribute("manualScore", safe(record.getRecordManualScore(), 0));
        model.addAttribute("reviewStatus", record.getRecordReviewStatus() == null ? "completed" : record.getRecordReviewStatus());
        return "grading/review";
    }

    @RequestMapping("/save")
    public String save(Integer recordId, HttpServletRequest request, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher == null) {
            return "redirect:/backLogin";
        }
        if (!canReviewRecord(teacher, recordId)) {
            return "redirect:/grading/list";
        }

        Record record = recordService.queryRecordById(recordId);
        if (record == null) {
            return "redirect:/grading/list";
        }
        List<QuestionPaper> questionPapers = paperService.paperQueryALlQuestionByIdOrderByType(record.getPaperId());
        List<RecordQuestionScore> savedScores = recordService.queryQuestionScoresByRecordId(recordId);
        Map<Integer, RecordQuestionScore> existing = toScoreMap(savedScores);

        int manualCount = 0;
        int completeCount = 0;
        int manualScore = 0;
        for (QuestionPaper qp : questionPapers) {
            if (!QuestionScoreHelper.requiresManualGrading(qp)) {
                continue;
            }
            manualCount++;
            Integer questionId = qp.getQuestionId();
            int maxScore = QuestionScoreHelper.maxScore(qp);
            String scoreText = request.getParameter("score_" + questionId);
            String comment = request.getParameter("comment_" + questionId);

            Integer score = parseScore(scoreText);
            if (score != null) {
                score = Math.max(0, Math.min(maxScore, score));
                RecordQuestionScore questionScore = new RecordQuestionScore();
                questionScore.setRecordId(recordId);
                questionScore.setQuestionId(questionId);
                questionScore.setScore(score);
                questionScore.setMaxScore(maxScore);
                questionScore.setComment(comment);
                questionScore.setGraderTeacherId(teacher.getTeacherId());
                recordService.saveQuestionScore(questionScore);
                manualScore += score;
                completeCount++;
            } else if (existing.containsKey(questionId) && existing.get(questionId).getScore() != null) {
                manualScore += existing.get(questionId).getScore();
                completeCount++;
            }
        }

        int autoScore = safe(record.getRecordAutoScore(), record.getRecordScore());
        boolean completed = manualCount == 0 || completeCount == manualCount;
        recordService.updateReviewResult(recordId, autoScore, manualScore, completed ? autoScore + manualScore : autoScore,
                completed ? "completed" : "pending");
        return "redirect:/grading/review/" + recordId;
    }

    private boolean canReviewRecord(Teacher teacher, Integer recordId) {
        if (teacher == null || recordId == null) {
            return false;
        }
        if (teacherScopeService.isAdmin(teacher)) {
            return true;
        }
        return recordService.countRecordOwnedByTeacher(recordId, teacher.getTeacherId()) > 0;
    }

    private List<Classe> filterClasses(Teacher teacher) {
        List<Classe> classes = classeService.getAll();
        if (teacher == null || teacherScopeService.isAdmin(teacher)) {
            return classes;
        }
        Set<Integer> allowedIds = teacherScopeService.allowedClassIds(teacher);
        List<Classe> filtered = new ArrayList<>();
        for (Classe classe : classes) {
            if (allowedIds.contains(classe.getClasseId())) {
                filtered.add(classe);
            }
        }
        return filtered;
    }

    private List<Subject> filterSubjects(Teacher teacher) {
        List<Subject> subjects = subjectService.getActive();
        if (teacher == null || teacherScopeService.isAdmin(teacher)) {
            return subjects;
        }
        Set<Integer> allowedIds = teacherScopeService.allowedSubjectIds(teacher);
        if (allowedIds.isEmpty()) {
            return subjects;
        }
        List<Subject> filtered = new ArrayList<>();
        for (Subject subject : subjects) {
            if (allowedIds.contains(subject.getSubjectId())) {
                filtered.add(subject);
            }
        }
        return filtered;
    }

    private List<Exam> filterExams(Teacher teacher) {
        List<Exam> exams = examService.getAllS();
        if (teacher == null || teacherScopeService.isAdmin(teacher)) {
            return exams;
        }
        List<Exam> filtered = new ArrayList<>();
        for (Exam exam : exams) {
            if (exam.getOwnerTeacherId() != null && exam.getOwnerTeacherId().equals(teacher.getTeacherId())) {
                filtered.add(exam);
            }
        }
        return filtered;
    }

    private List<GradingQuestion> buildQuestions(List<QuestionPaper> questionPapers, List<String> answers,
                                                 Map<Integer, RecordQuestionScore> scoreMap) {
        List<GradingQuestion> result = new ArrayList<>();
        if (questionPapers == null) {
            return result;
        }
        for (int i = 0; i < questionPapers.size(); i++) {
            QuestionPaper qp = questionPapers.get(i);
            String type = qp.getQuestion().getQuestionType();
            String answer = i < answers.size() ? answers.get(i) : "";
            boolean manual = QuestionScoreHelper.requiresManualGrading(qp);
            int maxScore = QuestionScoreHelper.maxScore(qp);
            GradingQuestion question = new GradingQuestion();
            question.setQuestionId(qp.getQuestionId());
            question.setQuestionType(type);
            question.setQuestionTypeName(QuestionScoreHelper.typeName(type));
            question.setQuestionName(qp.getQuestion().getQuestionName());
            question.setStudentAnswer(formatAnswer(type, answer));
            question.setCorrectAnswer(qp.getQuestion().getQuestionOpright());
            question.setManualRequired(manual);
            question.setMaxScore(maxScore);
            if (manual) {
                RecordQuestionScore score = scoreMap.get(qp.getQuestionId());
                if (score != null) {
                    question.setManualScore(score.getScore());
                    question.setComment(score.getComment());
                }
            } else {
                boolean correct = answer != null && answer.equals(qp.getQuestion().getQuestionOpright());
                question.setAutoCorrect(correct);
                question.setAutoScore(correct ? maxScore : 0);
            }
            result.add(question);
        }
        return result;
    }

    private List<GradingQuestion> collectManualQuestions(List<GradingQuestion> questions) {
        List<GradingQuestion> manual = new ArrayList<>();
        for (GradingQuestion question : questions) {
            if (question.isManualRequired()) {
                manual.add(question);
            }
        }
        return manual;
    }

    private Map<Integer, RecordQuestionScore> toScoreMap(List<RecordQuestionScore> scores) {
        Map<Integer, RecordQuestionScore> result = new HashMap<>();
        if (scores == null) {
            return result;
        }
        for (RecordQuestionScore score : scores) {
            result.put(score.getQuestionId(), score);
        }
        return result;
    }

    private String formatAnswer(String type, String answer) {
        if (!"c".equals(type) || answer == null || !answer.trim().startsWith("[")) {
            return answer == null ? "" : answer;
        }
        try {
            List<Map<String, Object>> items = mapper.readValue(answer, new TypeReference<List<Map<String, Object>>>() {
            });
            List<String> lines = new ArrayList<>();
            for (Map<String, Object> item : items) {
                Object subIndex = item.get("subIndex");
                int displayIndex = subIndex instanceof Number ? ((Number) subIndex).intValue() + 1 : lines.size() + 1;
                String sub = item.get("sub") == null ? "" : String.valueOf(item.get("sub"));
                String studentAnswer = item.get("studentAnswer") == null ? "" : String.valueOf(item.get("studentAnswer"));
                String correctAnswer = item.get("correctAnswer") == null ? "" : String.valueOf(item.get("correctAnswer"));
                lines.add("小问 " + displayIndex + "：" + sub + "\n作答：" + studentAnswer + (correctAnswer.isEmpty() ? "" : "\n参考：" + correctAnswer));
            }
            return String.join("\n\n", lines);
        } catch (Exception e) {
            return answer;
        }
    }

    private Integer parseScore(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer normalize(Integer value) {
        return value == null || value <= 0 ? null : value;
    }

    private int safe(Integer value, int fallback) {
        return value == null ? fallback : value;
    }
}
