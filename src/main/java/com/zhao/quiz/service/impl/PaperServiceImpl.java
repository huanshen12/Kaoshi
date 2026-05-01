package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.Question;
import com.zhao.quiz.domain.QuestionPaper;
import com.zhao.quiz.mapper.PaperMapper;
import com.zhao.quiz.service.PaperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Transactional
@Service
public class PaperServiceImpl implements PaperService {
    @Autowired
    private PaperMapper paperMapper;

    @Override
    public List<Paper> getAll() {
        return paperMapper.queryAll();
    }

    @Override
    public void addPaper(Paper paper) {
        paperMapper.addPaper(paper);
    }

    @Override
    public Paper getPaperById(Integer id) {
        return paperMapper.queryPaperById(id);
    }

    @Override
    public void editPaper(Paper paper) {
        paperMapper.editPaper(paper);
    }

    @Override
    public void deletePaperById(Integer id) {
        paperMapper.deletePaperById(id);
    }

    @Override
    public List<Paper> queryPaperNotAdvisor() {
        return paperMapper.queryPaperNotAdvisor();
    }

    @Override
    public List<Question> queryALlQuestionId() {
        return paperMapper.queryALlQuestionId();
    }

    @Override
    public List<QuestionPaper> paperQueryALlQuestionById(Integer id) {
        return paperMapper.paperQueryALlQuestionById(id);
    }

    @Override
    public List<Question> queryALlQuestionIdInPaperById(Integer paperId) {
        return paperMapper.queryALlQuestionIdInPaperById(paperId);
    }

    @Override
    public Paper queryPaperNameById(Integer id) {
        return paperMapper.queryPaperNameById(id);
    }

    @Override
    public void AddQuestionToPaperById(QuestionPaper questionPaper) {
        paperMapper.AddQuestionToPaperById(questionPaper);
    }

    @Override
    public void detachQuestionById(Integer qpId) {
        paperMapper.detachQuestionById(qpId);
    }

    @Override
    public int queryCountALlPaps() {
        return paperMapper.queryCountALlPaps();
    }

    @Override
    public List<QuestionPaper> paperQueryALlQuestionByIdOrderByType(Integer id) {
        return paperMapper.paperQueryALlQuestionByIdOrderByType(id);
    }

    @Override
    public List<String> queryPaperCoursesByPaperId(Integer paperId) {
        return paperMapper.queryPaperCoursesByPaperId(paperId);
    }

    @Override
    public Integer querySubjectIdByPaperId(Integer paperId) {
        Paper paper = paperMapper.queryPaperById(paperId);
        return paper != null ? paper.getSubjectId() : null;
    }

    @Override
    public List<Map<String, Object>> queryPaperShareByPaperId(Integer paperId) {
        return paperMapper.queryPaperShareByPaperId(paperId);
    }

    @Override
    public void savePaperShare(Integer paperId, List<Integer> teacherIds, Set<Integer> editableTeacherIds) {
        if (paperId == null) {
            return;
        }
        paperMapper.clearPaperShare(paperId);
        if (teacherIds == null || teacherIds.isEmpty()) {
            return;
        }
        for (Integer teacherId : teacherIds) {
            if (teacherId == null) {
                continue;
            }
            int canEdit = (editableTeacherIds != null && editableTeacherIds.contains(teacherId)) ? 1 : 0;
            paperMapper.addPaperShare(paperId, teacherId, canEdit);
        }
    }
}
