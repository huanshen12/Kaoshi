package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class Teacher {
    private Integer teacherId;
    private String teacherName;
    private String teacherAccount;
    private String teacherEmail;
    private String teacherPwd;
    private String teacherMajor;
    private String teachClasses;
    private String teachSubjects;
    private int power;
    private Integer subjectId;
    private Subject subject;
}
