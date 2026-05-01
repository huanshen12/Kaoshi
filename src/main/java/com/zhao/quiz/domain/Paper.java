package com.zhao.quiz.domain;

import lombok.Data;

@Data
public class Paper {
    private int paperId;
    private String paperName;
    private int scoreSin;
    private int scoreChe;
    private int scoreChePartial;
    private int scoreJug;
    private int scoreSub;
    private Integer ownerTeacherId;
    private String visibility;
    private Integer subjectId;
    private Subject subject;
}
