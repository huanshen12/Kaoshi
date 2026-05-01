package com.zhao.quiz.mapper;

import com.zhao.quiz.domain.Paper;
import com.zhao.quiz.domain.Question;
import com.zhao.quiz.domain.QuestionPaper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
@Mapper
public interface PaperMapper {
    List<Paper> queryAll();

    void addPaper(Paper paper);

    Paper queryPaperById(Integer id);

    void editPaper(Paper paper);

    void deletePaperById(Integer id);

    List<Paper> queryPaperNotAdvisor();

    List<Question> queryALlQuestionId();

    List<QuestionPaper> paperQueryALlQuestionById(Integer id);

    List<Question> queryALlQuestionIdInPaperById(Integer paperId);

    Paper queryPaperNameById(Integer id);

    void AddQuestionToPaperById(QuestionPaper questionPaper);

    void detachQuestionById(Integer qpId);

    @Select("select count(*) from paper")
    int queryCountALlPaps();

    List<QuestionPaper> paperQueryALlQuestionByIdOrderByType(Integer id);

    List<QuestionPaper> paperQueryALlQuestionIDByPaperIdOrderByType(Integer paperId);

    @Select("select count(*) from paper_share where paper_id=#{paperId} and teacher_id=#{teacherId}")
    int countPaperSharedWithTeacher(@Param("paperId") Integer paperId, @Param("teacherId") Integer teacherId);

    @Select("select count(*) from paper_share where paper_id=#{paperId} and teacher_id=#{teacherId} and can_edit=1")
    int countPaperEditableByTeacher(@Param("paperId") Integer paperId, @Param("teacherId") Integer teacherId);

    @Select("select distinct q.question_course from question_paper qp left join question q on qp.question_id=q.question_id where qp.paper_id=#{paperId}")
    List<String> queryPaperCoursesByPaperId(Integer paperId);

    List<Map<String, Object>> queryPaperShareByPaperId(@Param("paperId") Integer paperId);

    void clearPaperShare(@Param("paperId") Integer paperId);

    void addPaperShare(@Param("paperId") Integer paperId, @Param("teacherId") Integer teacherId, @Param("canEdit") Integer canEdit);

    @Select("select subject_id from paper where paper_id = #{paperId}")
    Integer queryPaperSubjectId(Integer paperId);
}
