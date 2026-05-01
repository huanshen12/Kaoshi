package com.zhao.quiz.mapper;

import com.zhao.quiz.domain.PapIdQuesCourse;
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
public interface QuestionMapper {
    List<Question> queryAll(Question question);

    void addQuestion(Question question);

    Question queryQuestionById(Integer id);

    void editQuestion(Question question);

    void deleteQuestionById(Integer id);

    List<Question> queryAllType();

    List<Question> queryAllCourse();

    int queryAllQuestionNums();

    List<Map> queryNumOfQuestionType();

    List<Question> queryAllQueIdNotInPaperById(PapIdQuesCourse papid);

    int AddAllQues(List<QuestionPaper> questionPapers);

    int queryIdByPapQue(Integer[] ques);

    @Select("select count(*) from question")
    int queryCountAllQues();

    @Select("select count(*) from question_share where question_id=#{questionId} and teacher_id=#{teacherId}")
    int countQuestionSharedWithTeacher(@Param("questionId") Integer questionId, @Param("teacherId") Integer teacherId);

    @Select("select count(*) from question_share where question_id=#{questionId} and teacher_id=#{teacherId} and can_edit=1")
    int countQuestionEditableByTeacher(@Param("questionId") Integer questionId, @Param("teacherId") Integer teacherId);

    List<Map<String, Object>> queryQuestionShareByQuestionId(@Param("questionId") Integer questionId);

    void clearQuestionShare(@Param("questionId") Integer questionId);

    void addQuestionShare(@Param("questionId") Integer questionId, @Param("teacherId") Integer teacherId, @Param("canEdit") Integer canEdit);
}
