package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class TeacherClassSubjectAssignment {
    private Integer classeId;
    private Integer subjectId;

    public TeacherClassSubjectAssignment() {
    }

    public TeacherClassSubjectAssignment(Integer classeId, Integer subjectId) {
        this.classeId = classeId;
        this.subjectId = subjectId;
    }

    public String getKey() {
        if (classeId == null || subjectId == null) {
            return "";
        }
        return classeId + "_" + subjectId;
    }
}
