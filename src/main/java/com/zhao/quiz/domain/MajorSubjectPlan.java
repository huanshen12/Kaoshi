package com.zhao.quiz.domain;

import lombok.Data;

import java.util.List;

@Data
public class MajorSubjectPlan {
    private Grade grade;
    private List<Integer> subjectIds;
}
