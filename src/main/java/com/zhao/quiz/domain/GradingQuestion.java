package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class GradingQuestion {
    private Integer questionId;
    private String questionType;
    private String questionTypeName;
    private String questionName;
    private String studentAnswer;
    private String correctAnswer;
    private boolean manualRequired;
    private boolean autoCorrect;
    private Integer autoScore;
    private Integer manualScore;
    private Integer maxScore;
    private String comment;
}
