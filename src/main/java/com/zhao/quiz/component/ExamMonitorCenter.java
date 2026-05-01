package com.zhao.quiz.component;

import com.zhao.quiz.domain.Exam;
import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.Student;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ExamMonitorCenter {

    private static final long ONLINE_TIMEOUT_MS = 3 * 60 * 1000L;
    private static final long DEFAULT_DURATION_MS = 60 * 60 * 1000L;

    private final ConcurrentHashMap<String, StudentExamState> states = new ConcurrentHashMap<>();

    public void onEnter(Exam exam, Paper paper, Student student) {
        if (exam == null || student == null) {
            return;
        }
        long now = System.currentTimeMillis();
        String stateKey = key(exam.getExamId(), student.getStudentId());
        StudentExamState state = states.computeIfAbsent(stateKey, k -> new StudentExamState());

        state.examId = exam.getExamId();
        state.paperId = exam.getPaperId();
        state.examName = paper != null ? paper.getPaperName() : "未命名试卷";
        state.studentId = student.getStudentId();
        state.studentName = student.getStudentName() == null ? "未知学生" : student.getStudentName();
        state.entryBeginMs = exam.getExamBegin() == null ? 0 : exam.getExamBegin().getTime();
        state.entryEndMs = exam.getExamEnd() == null ? 0 : exam.getExamEnd().getTime();

        long computedDuration = DEFAULT_DURATION_MS;
        Integer durationMinutes = exam.getExamDurationMinutes();
        if (durationMinutes != null && durationMinutes > 0) {
            computedDuration = durationMinutes * 60L * 1000L;
        } else if (state.entryEndMs > state.entryBeginMs) {
            computedDuration = state.entryEndMs - state.entryBeginMs;
        }
        state.durationMs = computedDuration;

        boolean firstEnter = state.enterAtMs == 0 || state.deadlineMs == 0;
        if (firstEnter) {
            state.enterAtMs = now;
            state.deadlineMs = now + state.durationMs;
            if (!state.submitted) {
                state.blurCount = 0;
                state.visibilityCount = 0;
                state.copyCount = 0;
                state.pasteCount = 0;
                state.outFocusMs = 0;
                state.riskScore = 0;
            }
        }

        state.lastActiveAtMs = now;
    }

    public void onHeartbeat(Integer examId, Student student, Integer blurCount, Integer visibilityCount,
                            Integer copyCount, Integer pasteCount, Long outFocusMs) {
        if (examId == null || student == null) {
            return;
        }
        String stateKey = key(examId, student.getStudentId());
        StudentExamState state = states.computeIfAbsent(stateKey, k -> {
            StudentExamState init = new StudentExamState();
            init.examId = examId;
            init.studentId = student.getStudentId();
            init.studentName = student.getStudentName() == null ? "未知学生" : student.getStudentName();
            init.enterAtMs = System.currentTimeMillis();
            init.deadlineMs = init.enterAtMs + DEFAULT_DURATION_MS;
            init.durationMs = DEFAULT_DURATION_MS;
            return init;
        });
        state.lastActiveAtMs = System.currentTimeMillis();
        mergeBehavior(state, blurCount, visibilityCount, copyCount, pasteCount, outFocusMs);
        state.riskScore = calculateRiskScore(state);
    }

    public void onSubmit(Integer examId, Student student, int score, double acc,
                         Integer blurCount, Integer visibilityCount, Integer copyCount, Integer pasteCount, Long outFocusMs) {
        if (examId == null || student == null) {
            return;
        }
        String stateKey = key(examId, student.getStudentId());
        StudentExamState state = states.computeIfAbsent(stateKey, k -> new StudentExamState());
        state.examId = examId;
        state.studentId = student.getStudentId();
        state.studentName = student.getStudentName() == null ? "未知学生" : student.getStudentName();
        if (state.enterAtMs == 0) {
            state.enterAtMs = System.currentTimeMillis();
        }
        if (state.deadlineMs == 0) {
            state.deadlineMs = state.enterAtMs + DEFAULT_DURATION_MS;
            state.durationMs = DEFAULT_DURATION_MS;
        }
        state.lastActiveAtMs = System.currentTimeMillis();
        mergeBehavior(state, blurCount, visibilityCount, copyCount, pasteCount, outFocusMs);
        state.submitted = true;
        state.score = score;
        state.acc = acc;
        state.riskScore = calculateRiskScore(state);
    }

    public boolean hasSubmitted(Integer examId, Integer studentId) {
        if (examId == null || studentId == null) {
            return false;
        }
        StudentExamState state = states.get(key(examId, studentId));
        return state != null && state.submitted;
    }

    public boolean canContinueExam(Integer examId, Integer studentId) {
        if (examId == null || studentId == null) {
            return false;
        }
        StudentExamState state = states.get(key(examId, studentId));
        return state != null && !state.submitted && state.deadlineMs > System.currentTimeMillis();
    }

    public boolean hasAttempt(Integer examId, Integer studentId) {
        if (examId == null || studentId == null) {
            return false;
        }
        StudentExamState state = states.get(key(examId, studentId));
        return state != null && state.enterAtMs > 0 && !state.submitted;
    }

    public long getDeadlineMs(Integer examId, Integer studentId) {
        if (examId == null || studentId == null) {
            return 0;
        }
        StudentExamState state = states.get(key(examId, studentId));
        return state == null ? 0 : state.deadlineMs;
    }

    public Map<String, Object> buildDashboard(List<Exam> exams) {
        long now = System.currentTimeMillis();
        List<Exam> allExams = exams == null ? new ArrayList<>() : exams;
        Map<Integer, Exam> examMap = new HashMap<>();
        int activeExamCount = 0;
        for (Exam exam : allExams) {
            examMap.put(exam.getExamId(), exam);
            if (isEntryWindowOpen(exam, now)) {
                activeExamCount++;
            }
        }

        List<StudentExamState> snapshot = new ArrayList<>(states.values());
        int onlineStudents = 0;
        int submitCount = 0;
        int suspiciousCount = 0;

        for (StudentExamState state : snapshot) {
            if (state.submitted) {
                submitCount++;
            }
            if (state.riskScore >= 60) {
                suspiciousCount++;
            }
            Exam exam = examMap.get(state.examId);
            boolean activeSession = !state.submitted && state.deadlineMs > now;
            if (activeSession && exam != null && isEntryWindowOpen(exam, now) && now - state.lastActiveAtMs <= ONLINE_TIMEOUT_MS) {
                onlineStudents++;
            }
        }

        List<Map<String, Object>> examOverview = buildExamOverview(allExams, snapshot, now);
        List<Map<String, Object>> suspiciousList = buildSuspiciousList(snapshot);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("activeExamCount", activeExamCount);
        payload.put("onlineStudents", onlineStudents);
        payload.put("submitCount", submitCount);
        payload.put("suspiciousCount", suspiciousCount);
        payload.put("examOverview", examOverview);
        payload.put("suspiciousList", suspiciousList);
        payload.put("serverTime", new Date(now));
        return payload;
    }

    private List<Map<String, Object>> buildExamOverview(List<Exam> exams, List<StudentExamState> snapshot, long now) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Exam exam : exams) {
            List<StudentExamState> examStates = new ArrayList<>();
            for (StudentExamState state : snapshot) {
                if (state.examId == exam.getExamId()) {
                    examStates.add(state);
                }
            }
            int entered = examStates.size();
            int submitted = 0;
            int inProgress = 0;
            double totalScore = 0.0;
            int scored = 0;
            for (StudentExamState state : examStates) {
                if (state.submitted) {
                    submitted++;
                    totalScore += state.score;
                    scored++;
                } else if (state.deadlineMs > now && now - state.lastActiveAtMs <= ONLINE_TIMEOUT_MS) {
                    inProgress++;
                }
            }
            double avgScore = scored == 0 ? 0.0 : Math.round((totalScore / scored) * 100.0) / 100.0;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("examId", exam.getExamId());
            row.put("paperName", exam.getPaper() == null ? "未命名试卷" : exam.getPaper().getPaperName());
            row.put("entered", entered);
            row.put("submitted", submitted);
            row.put("inProgress", inProgress);
            row.put("avgScore", avgScore);
            row.put("active", isEntryWindowOpen(exam, now));
            result.add(row);
        }
        result.sort(Comparator.comparing(row -> (Integer) row.get("examId"), Comparator.reverseOrder()));
        return result;
    }

    private List<Map<String, Object>> buildSuspiciousList(List<StudentExamState> snapshot) {
        List<StudentExamState> suspicious = new ArrayList<>();
        for (StudentExamState state : snapshot) {
            if (state.riskScore >= 35 || state.copyCount > 0 || state.pasteCount > 0) {
                suspicious.add(state);
            }
        }
        suspicious.sort(Comparator.comparing((StudentExamState s) -> s.riskScore).reversed());
        if (suspicious.size() > 12) {
            suspicious = suspicious.subList(0, 12);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (StudentExamState state : suspicious) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentName", state.studentName);
            row.put("examName", state.examName == null ? ("考试#" + state.examId) : state.examName);
            row.put("blurCount", state.blurCount);
            row.put("visibilityCount", state.visibilityCount);
            row.put("copyCount", state.copyCount);
            row.put("pasteCount", state.pasteCount);
            row.put("outFocusSeconds", Math.round(state.outFocusMs / 1000.0));
            row.put("riskScore", state.riskScore);
            row.put("riskLevel", riskLevel(state.riskScore));
            rows.add(row);
        }
        return rows;
    }

    private void mergeBehavior(StudentExamState state, Integer blurCount, Integer visibilityCount,
                               Integer copyCount, Integer pasteCount, Long outFocusMs) {
        if (blurCount != null) {
            state.blurCount = Math.max(state.blurCount, Math.max(0, blurCount));
        }
        if (visibilityCount != null) {
            state.visibilityCount = Math.max(state.visibilityCount, Math.max(0, visibilityCount));
        }
        if (copyCount != null) {
            state.copyCount = Math.max(state.copyCount, Math.max(0, copyCount));
        }
        if (pasteCount != null) {
            state.pasteCount = Math.max(state.pasteCount, Math.max(0, pasteCount));
        }
        if (outFocusMs != null) {
            state.outFocusMs = Math.max(state.outFocusMs, Math.max(0, outFocusMs));
        }
    }

    private double calculateRiskScore(StudentExamState state) {
        double score = 0;
        score += state.blurCount * 6.5;
        score += state.visibilityCount * 9.0;
        score += state.copyCount * 15.0;
        score += state.pasteCount * 12.0;
        score += (state.outFocusMs / 1000.0) / 18.0 * 5.0;
        return Math.min(100.0, Math.round(score * 10.0) / 10.0);
    }

    private String riskLevel(double riskScore) {
        if (riskScore >= 75) {
            return "高";
        }
        if (riskScore >= 45) {
            return "中";
        }
        return "低";
    }

    private boolean isEntryWindowOpen(Exam exam, long nowMs) {
        if (exam == null || exam.getExamBegin() == null || exam.getExamEnd() == null) {
            return false;
        }
        return nowMs >= exam.getExamBegin().getTime() && nowMs <= exam.getExamEnd().getTime();
    }

    private String key(Integer examId, Integer studentId) {
        return examId + ":" + studentId;
    }

    private static class StudentExamState {
        int examId;
        int paperId;
        String examName;
        int studentId;
        String studentName;
        long entryBeginMs;
        long entryEndMs;
        long durationMs;
        long enterAtMs;
        long deadlineMs;
        long lastActiveAtMs;
        int blurCount;
        int visibilityCount;
        int copyCount;
        int pasteCount;
        long outFocusMs;
        boolean submitted;
        int score;
        double acc;
        double riskScore;
    }
}
