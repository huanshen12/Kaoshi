package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class Subject {
    private int subjectId;
    private String subjectName;
    private String subjectCode;
    private int isActive;
}
