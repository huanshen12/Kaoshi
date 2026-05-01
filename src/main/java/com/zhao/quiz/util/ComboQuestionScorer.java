package com.zhao.quiz.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;

public class ComboQuestionScorer {

    private static final ObjectMapper mapper = new ObjectMapper();

    public static class ScoreResult {
        public double correctCount;
        public int score;
        public int totalSubQuestions;
        public String answerJson;

        public ScoreResult(double correctCount, int score, int totalSubQuestions, String answerJson) {
            this.correctCount = correctCount;
            this.score = score;
            this.totalSubQuestions = totalSubQuestions;
            this.answerJson = answerJson;
        }
    }

    public static ScoreResult score(String subJson, int questionId, HttpServletRequest request, int scorePerSub) {
        if (subJson == null || subJson.trim().isEmpty()) {
            return new ScoreResult(0, 0, 0, "[]");
        }

        try {
            List<Map<String, Object>> subs = mapper.readValue(subJson, List.class);
            List<Map<String, Object>> answers = new ArrayList<>();
            double correctCount = 0;
            int totalSubs = subs.size();

            for (int i = 0; i < subs.size(); i++) {
                Map<String, Object> sub = subs.get(i);
                String type = (String) sub.get("type");
                String correctAnswer = (String) sub.get("answer");
                String inputName = "optionsSelect" + questionId + "_" + i;

                String studentAnswer = "";
                if ("y".equals(type)) {
                    String[] values = request.getParameterValues(inputName);
                    if (values != null) {
                        StringBuilder sb = new StringBuilder();
                        for (String v : values) {
                            if (v != null) sb.append(v.trim());
                        }
                        studentAnswer = sb.toString();
                    }
                } else {
                    String val = request.getParameter(inputName);
                    if (val != null) {
                        studentAnswer = val.trim();
                    }
                }

                Map<String, Object> ansItem = new HashMap<>();
                ansItem.put("subIndex", i);
                ansItem.put("studentAnswer", studentAnswer);
                ansItem.put("correctAnswer", correctAnswer);
                ansItem.put("type", type);

                if (correctAnswer != null && correctAnswer.equals(studentAnswer)) {
                    correctCount++;
                    ansItem.put("isCorrect", true);
                } else {
                    ansItem.put("isCorrect", false);
                }

                answers.add(ansItem);
            }

            int score = (int) Math.round((correctCount / totalSubs) * scorePerSub);
            return new ScoreResult(correctCount, score, totalSubs, mapper.writeValueAsString(answers));

        } catch (Exception e) {
            return new ScoreResult(0, 0, 0, "[]");
        }
    }

    public static String collectAnswers(String subJson, int questionId, HttpServletRequest request) {
        if (subJson == null || subJson.trim().isEmpty()) {
            String value = request.getParameter("optionsSelect" + questionId);
            return value == null ? "" : value.trim();
        }

        try {
            List<Map<String, Object>> subs = mapper.readValue(subJson, List.class);
            List<Map<String, Object>> answers = new ArrayList<>();

            for (int i = 0; i < subs.size(); i++) {
                Map<String, Object> sub = subs.get(i);
                String type = (String) sub.get("type");
                String inputName = "optionsSelect" + questionId + "_" + i;

                String studentAnswer = "";
                if ("y".equals(type)) {
                    String[] values = request.getParameterValues(inputName);
                    if (values != null) {
                        StringBuilder sb = new StringBuilder();
                        for (String v : values) {
                            if (v != null) {
                                sb.append(v.trim());
                            }
                        }
                        studentAnswer = sb.toString();
                    }
                } else {
                    String val = request.getParameter(inputName);
                    if (val != null) {
                        studentAnswer = val.trim();
                    }
                }

                Map<String, Object> ansItem = new HashMap<>();
                ansItem.put("subIndex", i);
                ansItem.put("sub", sub.get("sub"));
                ansItem.put("type", type);
                ansItem.put("studentAnswer", studentAnswer);
                ansItem.put("correctAnswer", sub.get("answer"));
                answers.add(ansItem);
            }

            return mapper.writeValueAsString(answers);
        } catch (Exception e) {
            String value = request.getParameter("optionsSelect" + questionId);
            return value == null ? "" : value.trim();
        }
    }
}
