package com.zhao.quiz.service;

import java.util.Map;
import java.util.Set;

public interface AnalyticsService {
    Map<String, Object> getStudentLearningProfile(Integer studentId);

    Map<String, Object> getClassInsight(Integer classeId, Integer examId, String questionCourse);

    Map<String, Object> getClassInsight(Integer classeId, Integer examId, String questionCourse, Integer subjectId);

    Map<String, Object> getClassInsight(Integer classeId, Integer examId, String questionCourse, Integer subjectId,
                                        Set<Integer> allowedSubjectIds);

    Map<String, Object> getTeacherDashboard(Integer teacherId);
}
