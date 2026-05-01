package com.zhao.quiz.util;

import com.zhao.quiz.domain.QuestionPaper;

public class QuestionScoreHelper {

    private QuestionScoreHelper() {
    }

    public static boolean requiresManualGrading(QuestionPaper questionPaper) {
        if (questionPaper == null || questionPaper.getQuestion() == null) {
            return false;
        }
        String type = questionPaper.getQuestion().getQuestionType();
        return "s".equals(type) || "c".equals(type);
    }

    public static boolean isObjectiveType(String type) {
        return "x".equals(type) || "y".equals(type) || "z".equals(type);
    }

    public static int maxScore(QuestionPaper questionPaper) {
        if (questionPaper == null || questionPaper.getQuestion() == null || questionPaper.getPaper() == null) {
            return 0;
        }
        String type = questionPaper.getQuestion().getQuestionType();
        if ("x".equals(type)) {
            return questionPaper.getPaper().getScoreSin();
        }
        if ("y".equals(type)) {
            return questionPaper.getPaper().getScoreChe();
        }
        if ("s".equals(type) || "c".equals(type)) {
            return questionPaper.getPaper().getScoreSub();
        }
        return questionPaper.getPaper().getScoreJug();
    }

    public static String typeName(String type) {
        if ("x".equals(type)) {
            return "单选题";
        }
        if ("y".equals(type)) {
            return "多选题";
        }
        if ("z".equals(type)) {
            return "判断题";
        }
        if ("s".equals(type)) {
            return "主观题";
        }
        if ("c".equals(type)) {
            return "组合题";
        }
        return "其他题";
    }
}
