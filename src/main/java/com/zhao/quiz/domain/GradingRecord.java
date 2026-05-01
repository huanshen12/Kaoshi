package com.zhao.quiz.domain;

import lombok.Data;

import java.util.Date;

@Data
public class GradingRecord {
    private Integer recordId;
    private String recordName;
    private Integer studentId;
    private String studentName;
    private String studentAccount;
    private Integer examId;
    private Integer paperId;
    private String paperName;
    private Integer classeId;
    private String classeName;
    private Integer gradeId;
    private String gradeName;
    private Integer subjectId;
    private String subjectName;
    private Integer recordScore;
    private Integer recordAutoScore;
    private Integer recordManualScore;
    private Double recordAcc;
    private String recordReviewStatus;
    private Integer manualQuestionCount;
    private Integer gradedManualCount;
    private Date examBegin;
    private Date examEnd;

    public boolean isPending() {
        return "pending".equals(recordReviewStatus);
    }
}
