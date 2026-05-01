package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class PapIdQuesCourse {
    private Integer papid;
    private String questionCourse;
    private String questionType;

    public PapIdQuesCourse(Integer papid, String questionCourse) {
        this.papid = papid;
        this.questionCourse = questionCourse;
    }

    public PapIdQuesCourse(Integer papid, String questionCourse, String questionType) {
        this.papid = papid;
        this.questionCourse = questionCourse;
        this.questionType = questionType;
    }

    public PapIdQuesCourse() {
    }

    public Integer getPapid() {
        return papid;
    }

    public void setPapid(Integer papid) {
        this.papid = papid;
    }

    public String getQuestionCourse() {
        return questionCourse;
    }

    public void setQuestionCourse(String questionCourse) {
        this.questionCourse = questionCourse;
    }

    public String getQuestionType() {
        return questionType;
    }

    public void setQuestionType(String questionType) {
        this.questionType = questionType;
    }
}
