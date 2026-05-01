package com.zhao.quiz.service;

import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.Question;
import com.zhao.quiz.domain.QuestionPaper;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface PaperService {
    List<Paper> getAll();

    void addPaper(Paper paper);

    Paper getPaperById(Integer id);

    void editPaper(Paper paper);

    void deletePaperById(Integer id);

    List<Paper> queryPaperNotAdvisor();

    List<Question> queryALlQuestionId();

    List<QuestionPaper> paperQueryALlQuestionById(Integer id);

    List<Question> queryALlQuestionIdInPaperById(Integer paperId);

    Paper queryPaperNameById(Integer id);

    void AddQuestionToPaperById(QuestionPaper questionPaper);

    void detachQuestionById(Integer qpId);

    int queryCountALlPaps();

    List<QuestionPaper> paperQueryALlQuestionByIdOrderByType(Integer id);

    List<String> queryPaperCoursesByPaperId(Integer paperId);

    Integer querySubjectIdByPaperId(Integer paperId);

    List<Map<String, Object>> queryPaperShareByPaperId(Integer paperId);

    void savePaperShare(Integer paperId, List<Integer> teacherIds, Set<Integer> editableTeacherIds);
}
