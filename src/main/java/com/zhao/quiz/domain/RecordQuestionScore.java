package com.zhao.quiz.domain;

import lombok.Data;

import java.util.Date;

@Data
public class RecordQuestionScore {
    private Integer id;
    private Integer recordId;
    private Integer questionId;
    private Integer score;
    private Integer maxScore;
    private String comment;
    private Integer graderTeacherId;
    private Date gradedAt;
}
