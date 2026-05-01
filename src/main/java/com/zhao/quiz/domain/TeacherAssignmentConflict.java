package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class TeacherAssignmentConflict {
    private Integer teacherId;
    private String teacherName;
    private Integer classeId;
    private String classeName;
    private String classeGrade;
    private String classeMajor;
    private String subjectName;
}
