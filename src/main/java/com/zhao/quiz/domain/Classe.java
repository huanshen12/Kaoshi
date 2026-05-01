package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class Classe {
    private int classeId;
    private String classeName;
    private int teacherId;
    private String classeGrade;
    private String classeMajor;
    private Integer majorId;
    private int gradeId;
    private Teacher teacher;
    private Grade grade;
    private Major major;
    private String subjectNames;
    private String subjectIds;

    public String getDisplayName() {
        String gradeText = clean(classeGrade);
        String majorText = clean(classeMajor);
        String classText = clean(classeName);
        return gradeText + " / " + majorText + " / " + classText;
    }

    private String clean(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "未配置";
        }
        return value.trim();
    }
}
