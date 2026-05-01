package com.zhao.quiz.domain;

import lombok.Data;

import java.util.Date;

@Data
public class RecordExamSummary {
    private Integer examId;
    private Integer paperId;
    private String paperName;
    private Integer subjectId;
    private String subjectName;
    private String gradeNames;
    private String classeNames;
    private Date examBegin;
    private Date examEnd;
    private Integer submittedCount;
    private Integer pendingCount;
    private Integer completedCount;
    private Double avgScore;
    private Integer manualQuestionCount;
}
