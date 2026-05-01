package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class Major {
    private Integer majorId;
    private String majorName;
    private String majorCode;
    private Integer isActive;
}
