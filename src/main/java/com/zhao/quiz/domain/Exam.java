package com.zhao.quiz.domain;

import lombok.Data;

import java.util.Date;
@Data
public class Exam {
    private int examId;
    private int paperId;
    private Date examBegin;
    private Date examEnd;
    private Integer examDurationMinutes;
    private String targetClasseNames;
    private String targetGradeIds;
    private Integer ownerTeacherId;
    private Paper paper;
}
