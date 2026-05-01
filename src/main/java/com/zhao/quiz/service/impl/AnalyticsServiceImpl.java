package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Exam;
import com.zhao.quiz.domain.QuestionPaper;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.domain.RecordQuestionScore;
import com.zhao.quiz.domain.Student;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.mapper.ClasseMapper;
import com.zhao.quiz.mapper.ExamMapper;
import com.zhao.quiz.mapper.PaperMapper;
import com.zhao.quiz.mapper.RecordMapper;
import com.zhao.quiz.mapper.StudentMapper;
import com.zhao.quiz.mapper.TeacherMapper;
import com.zhao.quiz.service.AnalyticsService;
import com.zhao.quiz.util.QuestionScoreHelper;
import com.zhao.quiz.util.RecordAnswerCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsServiceImpl.class);

    @Autowired
    private RecordMapper recordMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ExamMapper examMapper;

    @Autowired
    private PaperMapper paperMapper;

    @Autowired
    private ClasseMapper classeMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Override
    public Map<String, Object> getStudentLearningProfile(Integer studentId) {
        Map<String, Object> result = new HashMap<>();
        Student student = studentMapper.getStudentById(studentId);
        if (student == null) {
            return result;
        }

        List<Record> records = recordMapper.queryAllExamById(studentId);
        records.sort((a, b) -> b.getRecordId() - a.getRecordId());

        List<Map<String, Object>> scoreTrend = new ArrayList<>();
        double totalScore = 0D;
        double totalAcc = 0D;
        int count = 0;
        List<Record> recentRecords = records.subList(0, Math.min(5, records.size()));

        for (int i = 0; i < recentRecords.size(); i++) {
            Record r = recentRecords.get(i);
            Map<String, Object> item = new HashMap<>();
            double scoreRate = calculateRecordScoreRate(r);
            item.put("examName", r.getRecordName());
            item.put("score", r.getRecordScore());
            item.put("acc", Math.round(scoreRate * 1000D) / 10D);
            item.put("index", i + 1);
            scoreTrend.add(item);
            totalScore += r.getRecordScore();
            totalAcc += scoreRate;
            count++;
        }

        Collections.reverse(scoreTrend);
        double avgScore = count > 0 ? totalScore / count : 0D;
        double avgAcc = count > 0 ? totalAcc / count : 0D;

        double predictedScore = predictNextScore(scoreTrend);
        log.info("getStudentLearningProfile: studentId={}, scoreTrend.size()={}, predictedScore={}", 
                studentId, scoreTrend.size(), predictedScore);
        if (!scoreTrend.isEmpty() && predictedScore > 0) {
            scoreTrend.get(0).put("predictedScore", predictedScore);
        }
        List<Map<String, Object>> radarData = calculateTypeScoreRates(recentRecords);
        List<Map<String, Object>> weakPoints = analyzeWeakPoints(records);
        List<String> suggestions = generateSuggestions(avgAcc, radarData);

        result.put("studentName", student.getStudentName());
        result.put("totalExams", records.size());
        result.put("avgScore", Math.round(avgScore * 10D) / 10D);
        result.put("avgAcc", Math.round(avgAcc * 1000D) / 10D);
        result.put("scoreTrend", scoreTrend);
        result.put("predictedScore", Math.round(predictedScore * 10D) / 10D);
        result.put("radarData", radarData);
        result.put("weakPoints", weakPoints);
        result.put("suggestions", suggestions);

        return result;
    }

    private double predictNextScore(List<Map<String, Object>> scoreTrend) {
        log.info("predictNextScore called, scoreTrend.size()={}", scoreTrend.size());
        if (scoreTrend.size() < 2) {
            log.info("predictNextScore: not enough data, returning 0");
            return 0D;
        }
        double sumX = 0D;
        double sumY = 0D;
        double sumXY = 0D;
        double sumX2 = 0D;
        int n = scoreTrend.size();
        for (int i = 0; i < n; i++) {
            double x = i + 1;
            double y = ((Number) scoreTrend.get(i).get("score")).doubleValue();
            log.info("predictNextScore: i={}, x={}, y={}", i, x, y);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }
        double denominator = n * sumX2 - sumX * sumX;
        if (Math.abs(denominator) < 0.000001D) {
            log.info("predictNextScore: denominator too small, returning 0");
            return 0D;
        }
        double slope = (n * sumXY - sumX * sumY) / denominator;
        double intercept = (sumY - slope * sumX) / n;
        double predicted = Math.max(0D, Math.min(100D, slope * (n + 1) + intercept));
        log.info("predictNextScore: n={}, slope={}, intercept={}, predicted={}", n, slope, intercept, predicted);
        return predicted;
    }

    private List<Map<String, Object>> calculateTypeScoreRates(List<Record> records) {
        LinkedHashMap<String, String> typeLabels = new LinkedHashMap<>();
        typeLabels.put("x", "单选题");
        typeLabels.put("y", "多选题");
        typeLabels.put("z", "判断题");
        typeLabels.put("s", "主观题");
        typeLabels.put("c", "组合题");

        Map<String, Integer> maxScoreMap = new HashMap<>();
        Map<String, Integer> actualScoreMap = new HashMap<>();

        for (Record record : records) {
            if (record.getPaperId() <= 0) {
                continue;
            }
            List<QuestionPaper> questions = paperMapper.paperQueryALlQuestionById(record.getPaperId());
            List<String> answers = RecordAnswerCodec.decodeAndPad(record.getRecordAnswer(), questions.size());
            Map<Integer, RecordQuestionScore> manualScores = queryManualScoreMap(record.getRecordId());

            for (int i = 0; i < questions.size(); i++) {
                QuestionPaper questionPaper = questions.get(i);
                if (questionPaper.getQuestion() == null) {
                    continue;
                }
                String type = questionPaper.getQuestion().getQuestionType();
                if (!typeLabels.containsKey(type)) {
                    continue;
                }
                int maxScore = QuestionScoreHelper.maxScore(questionPaper);
                if (maxScore <= 0) {
                    continue;
                }

                Integer actualScore = calculateQuestionActualScore(questionPaper, answers.get(i), manualScores);
                if (actualScore == null) {
                    continue;
                }
                maxScoreMap.put(type, maxScoreMap.getOrDefault(type, 0) + maxScore);
                actualScoreMap.put(type, actualScoreMap.getOrDefault(type, 0) + clampScore(actualScore, maxScore));
            }
        }

        List<Map<String, Object>> radarData = new ArrayList<>();
        for (Map.Entry<String, String> entry : typeLabels.entrySet()) {
            String type = entry.getKey();
            int maxScore = maxScoreMap.getOrDefault(type, 0);
            int actualScore = actualScoreMap.getOrDefault(type, 0);
            double value = maxScore > 0 ? (double) actualScore * 100D / maxScore : 0D;

            Map<String, Object> item = new HashMap<>();
            item.put("type", type);
            item.put("name", entry.getValue());
            item.put("value", Math.round(value * 10D) / 10D);
            item.put("hasData", maxScore > 0);
            radarData.add(item);
        }
        return radarData;
    }

    private Map<Integer, RecordQuestionScore> queryManualScoreMap(Integer recordId) {
        if (recordId == null || recordId <= 0) {
            return Collections.emptyMap();
        }
        List<RecordQuestionScore> scores = recordMapper.queryQuestionScoresByRecordId(recordId);
        if (scores == null || scores.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Integer, RecordQuestionScore> result = new HashMap<>();
        for (RecordQuestionScore score : scores) {
            if (score != null && score.getQuestionId() != null) {
                result.put(score.getQuestionId(), score);
            }
        }
        return result;
    }

    private Integer calculateQuestionActualScore(QuestionPaper questionPaper, String answer,
                                                 Map<Integer, RecordQuestionScore> manualScores) {
        String type = questionPaper.getQuestion().getQuestionType();
        int maxScore = QuestionScoreHelper.maxScore(questionPaper);
        if (QuestionScoreHelper.requiresManualGrading(questionPaper)) {
            RecordQuestionScore score = manualScores.get(questionPaper.getQuestionId());
            if (score == null || score.getScore() == null) {
                return null;
            }
            int scoreMax = score.getMaxScore() == null || score.getMaxScore() <= 0 ? maxScore : score.getMaxScore();
            return clampScore(score.getScore(), scoreMax);
        }
        String userAns = normalize(answer);
        String rightAns = normalize(questionPaper.getQuestion().getQuestionOpright());
        if (userAns.isEmpty() || rightAns.isEmpty()) {
            return 0;
        }
        if ("y".equals(type)) {
            if (isMultiAnswerExactlyRight(userAns, rightAns)) {
                return maxScore;
            }
            if (isMultiAnswerMissingOnly(userAns, rightAns)) {
                return clampScore(questionPaper.getPaper().getScoreChePartial(), maxScore);
            }
            return 0;
        }
        return userAns.equals(rightAns) ? maxScore : 0;
    }

    private int clampScore(Integer score, int maxScore) {
        if (score == null) {
            return 0;
        }
        return Math.max(0, Math.min(maxScore, score));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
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

    private double calculateRecordScoreRate(Record record) {
        if (record == null || record.getPaperId() <= 0) {
            return record != null && record.getRecordAcc() != null ? record.getRecordAcc() : 0D;
        }
        int maxScore = calculatePaperMaxScore(record.getPaperId());
        if (maxScore <= 0) {
            return record.getRecordAcc() == null ? 0D : record.getRecordAcc();
        }
        return Math.max(0D, Math.min(1D, (double) record.getRecordScore() / maxScore));
    }

    private int calculatePaperMaxScore(Integer paperId) {
        if (paperId == null || paperId <= 0) {
            return 0;
        }
        List<QuestionPaper> questions = paperMapper.paperQueryALlQuestionById(paperId);
        if (questions == null || questions.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (QuestionPaper questionPaper : questions) {
            total += QuestionScoreHelper.maxScore(questionPaper);
        }
        return total;
    }

    private List<Map<String, Object>> analyzeWeakPoints(List<Record> records) {
        List<Map<String, Object>> weakPoints = new ArrayList<>();
        if (records.isEmpty()) {
            return weakPoints;
        }
        Record worst = records.stream().min(Comparator.comparingDouble(this::calculateRecordScoreRate)).orElse(null);
        double worstRate = calculateRecordScoreRate(worst);
        if (worst != null && worstRate < 0.7D) {
            Map<String, Object> wp = new HashMap<>();
            wp.put("examName", worst.getRecordName());
            wp.put("acc", Math.round(worstRate * 1000D) / 10D);
            wp.put("type", worstRate < 0.5D ? "薄弱" : "待提升");
            wp.put("suggestion", worstRate < 0.5D ? "建议系统复习基础知识并安排补强训练" : "建议针对低得分题型进行巩固");
            weakPoints.add(wp);
        }
        return weakPoints;
    }

    private List<String> generateSuggestions(double avgAcc, List<Map<String, Object>> radarData) {
        List<String> suggestions = new ArrayList<>();
        
        boolean hasAnyData = false;
        for (Map<String, Object> radar : radarData) {
            if (Boolean.TRUE.equals(radar.get("hasData"))) {
                hasAnyData = true;
                break;
            }
        }
        
        if (!hasAnyData) {
            suggestions.add("暂无考试数据，请先参加考试。");
            return suggestions;
        }
        
        if (avgAcc < 0.6D) {
            suggestions.add("整体得分率偏低，建议先强化基础知识。");
        } else if (avgAcc < 0.8D) {
            suggestions.add("整体状态良好，建议针对薄弱题型加强训练。");
        } else {
            suggestions.add("整体表现优秀，可增加综合难题训练。");
        }

        for (Map<String, Object> radar : radarData) {
            boolean hasData = Boolean.TRUE.equals(radar.get("hasData"));
            if (!hasData) {
                continue;
            }
            double value = ((Number) radar.get("value")).doubleValue();
            String name = (String) radar.get("name");
            if (value < 60D) {
                suggestions.add(name + "得分率较低，建议优先补强。");
            }
        }

        if (suggestions.size() < 2) {
            suggestions.add("保持稳定练习节奏，定期复盘错题。");
        }
        return suggestions;
    }

    @Override
    public Map<String, Object> getClassInsight(Integer classeId, Integer examId, String questionCourse) {
        Map<String, Object> result = new HashMap<>();
        if (classeId == null) {
            return result;
        }

        Classe classe = classeMapper.queryClasseById(classeId);
        result.put("classeName", classe != null ? classe.getClasseName() : "未知班级");

        List<Student> students = studentMapper.queryByClasseId(classeId);
        result.put("totalStudents", students.size());

        List<Map<String, Object>> examRecords = new ArrayList<>();
        double totalScore = 0D;
        double maxScore = 0D;
        int passCount = 0;
        int passThreshold = 60;

        for (Student student : students) {
            List<Record> records = recordMapper.queryAllExamById(student.getStudentId());
            for (Record r : records) {
                if (examId != null && (r.getExamId() == null || !r.getExamId().equals(examId))) {
                    continue;
                }
                if (questionCourse != null && !questionCourse.trim().isEmpty()) {
                    List<String> courses = paperMapper.queryPaperCoursesByPaperId(r.getPaperId());
                    if (courses == null || !courses.contains(questionCourse)) {
                        continue;
                    }
                }

                Map<String, Object> rec = new HashMap<>();
                rec.put("studentId", student.getStudentId());
                rec.put("studentName", student.getStudentName());
                rec.put("score", r.getRecordScore());
                rec.put("acc", Math.round(r.getRecordAcc() * 1000D) / 10D);
                rec.put("examName", r.getRecordName());
                examRecords.add(rec);

                totalScore += r.getRecordScore();
                maxScore = Math.max(maxScore, r.getRecordScore());
                if (r.getRecordScore() >= passThreshold) {
                    passCount++;
                }
            }
        }

        int recordCount = examRecords.size();
        double avgScore = recordCount > 0 ? totalScore / recordCount : 0D;
        double passRate = recordCount > 0 ? (double) passCount * 100D / recordCount : 0D;

        result.put("avgScore", Math.round(avgScore * 10D) / 10D);
        result.put("maxScore", maxScore);
        result.put("passRate", Math.round(passRate * 10D) / 10D);
        result.put("records", examRecords);

        List<Map<String, Object>> riskStudents = new ArrayList<>();
        examRecords.sort((a, b) -> ((Number) a.get("score")).intValue() - ((Number) b.get("score")).intValue());
        for (int i = 0; i < Math.min(5, examRecords.size()); i++) {
            Map<String, Object> rec = examRecords.get(i);
            if (((Number) rec.get("score")).intValue() < 60) {
                Map<String, Object> risk = new HashMap<>();
                risk.put("studentName", rec.get("studentName"));
                risk.put("score", rec.get("score"));
                risk.put("risk", "成绩偏低");
                riskStudents.add(risk);
            }
        }
        result.put("riskStudents", riskStudents);

        return result;
    }

    @Override
    public Map<String, Object> getClassInsight(Integer classeId, Integer examId, String questionCourse, Integer subjectId) {
        return getClassInsight(classeId, examId, questionCourse, subjectId, null);
    }

    @Override
    public Map<String, Object> getClassInsight(Integer classeId, Integer examId, String questionCourse, Integer subjectId,
                                               Set<Integer> allowedSubjectIds) {
        Map<String, Object> result = new HashMap<>();
        if (classeId == null) {
            return result;
        }

        Classe classe = classeMapper.queryClasseById(classeId);
        result.put("classeName", classe != null ? classe.getClasseName() : "未知班级");

        List<Student> students = studentMapper.queryByClasseId(classeId);
        result.put("totalStudents", students.size());

        List<Map<String, Object>> examRecords = new ArrayList<>();
        double totalScore = 0D;
        double maxScore = 0D;
        int passCount = 0;
        int passThreshold = 60;

        for (Student student : students) {
            List<Record> records = recordMapper.queryAllExamById(student.getStudentId());
            for (Record r : records) {
                if (examId != null && (r.getExamId() == null || !r.getExamId().equals(examId))) {
                    continue;
                }
                Integer paperSubjectId = paperMapper.queryPaperSubjectId(r.getPaperId());
                if (subjectId != null && subjectId > 0) {
                    if (paperSubjectId == null || !paperSubjectId.equals(subjectId)) {
                        continue;
                    }
                } else if (allowedSubjectIds != null) {
                    if (allowedSubjectIds.isEmpty() || paperSubjectId == null || !allowedSubjectIds.contains(paperSubjectId)) {
                        continue;
                    }
                } else if (questionCourse != null && !questionCourse.trim().isEmpty()) {
                    List<String> courses = paperMapper.queryPaperCoursesByPaperId(r.getPaperId());
                    if (courses == null || !courses.contains(questionCourse)) {
                        continue;
                    }
                }

                Map<String, Object> rec = new HashMap<>();
                rec.put("studentId", student.getStudentId());
                rec.put("studentName", student.getStudentName());
                rec.put("score", r.getRecordScore());
                rec.put("acc", Math.round(r.getRecordAcc() * 1000D) / 10D);
                rec.put("examName", r.getRecordName());
                examRecords.add(rec);

                totalScore += r.getRecordScore();
                maxScore = Math.max(maxScore, r.getRecordScore());
                if (r.getRecordScore() >= passThreshold) {
                    passCount++;
                }
            }
        }

        int recordCount = examRecords.size();
        double avgScore = recordCount > 0 ? totalScore / recordCount : 0D;
        double passRate = recordCount > 0 ? (double) passCount * 100D / recordCount : 0D;

        result.put("avgScore", Math.round(avgScore * 10D) / 10D);
        result.put("maxScore", maxScore);
        result.put("passRate", Math.round(passRate * 10D) / 10D);
        result.put("records", examRecords);

        List<Map<String, Object>> riskStudents = new ArrayList<>();
        examRecords.sort((a, b) -> ((Number) a.get("score")).intValue() - ((Number) b.get("score")).intValue());
        for (int i = 0; i < Math.min(5, examRecords.size()); i++) {
            Map<String, Object> rec = examRecords.get(i);
            if (((Number) rec.get("score")).intValue() < 60) {
                Map<String, Object> risk = new HashMap<>();
                risk.put("studentName", rec.get("studentName"));
                risk.put("score", rec.get("score"));
                risk.put("risk", "成绩偏低");
                riskStudents.add(risk);
            }
        }
        result.put("riskStudents", riskStudents);

        return result;
    }

    @Override
    public Map<String, Object> getTeacherDashboard(Integer teacherId) {
        Map<String, Object> result = new HashMap<>();
        Teacher teacher = teacherMapper.queryTeacherById(teacherId);
        if (teacher == null) {
            return result;
        }

        result.put("teacherName", teacher.getTeacherName());

        List<Exam> exams = examMapper.getAllS();
        result.put("totalExams", exams.size());

        List<Record> allRecords = recordMapper.queryAll();
        result.put("totalRecords", allRecords.size());

        double totalScore = 0D;
        int count = 0;
        for (Record r : allRecords) {
            totalScore += r.getRecordScore();
            count++;
        }
        result.put("overallAvgScore", count > 0 ? Math.round(totalScore / count * 10D) / 10D : 0D);

        return result;
    }
}
