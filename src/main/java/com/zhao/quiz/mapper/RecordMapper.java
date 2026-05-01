package com.zhao.quiz.mapper;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.GradingRecord;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.domain.RecordExam;
import com.zhao.quiz.domain.RecordExamSummary;
import com.zhao.quiz.domain.RecordQuestionScore;
import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.domain.Toscore;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
@Mapper
public interface RecordMapper {
    void addRecord(Record record);

    List<Record> queryAll();

    @Delete("delete from record where record_id=#{id}")
    void deleteById(Integer id);

    List<Record> queryAllExamById(Integer id);

    @Select("select paper_id from record where record_id=#{id}")
    Integer queryByRecordId(Integer id);

    @Select("select record_answer from record where record_id=#{id}")
    String queryAnsByRecordId(Integer id);

    @Select("select count(*) from record where student_id=#{studentId} and paper_id=#{paperId}")
    int queryCountByStudentAndPaper(@Param("studentId") Integer studentId, @Param("paperId") Integer paperId);

    @Select("select count(*) from record where student_id=#{studentId} and exam_id=#{examId}")
    int queryCountByStudentAndExam(@Param("studentId") Integer studentId, @Param("examId") Integer examId);

    @Select("select distinct exam_id from record where student_id=#{studentId} and exam_id is not null")
    List<Integer> querySubmittedExamIds(@Param("studentId") Integer studentId);

    @Select("select count(*) from record where record_id=#{recordId} and student_id=#{studentId}")
    int queryCountByRecordAndStudent(@Param("recordId") Integer recordId, @Param("studentId") Integer studentId);

    List<Record> queryRankScoreRecord();

    List<Record> queryRankAccRecord();

    List<Record> queryAllExam();

    List<Classe> queryAllClass(String exaName);

    int queryAllScore(RecordExam recordExam);

    int queryAccScore(RecordExam recordExam);

    void AddToScore(Toscore toscore);

    int queryBooleanToscore(Integer paperId);

    int queryToscore(int paperId);

    @Select("SELECT DATE(e.exam_end) AS stat_date, ROUND(AVG(r.record_score), 1) AS avg_score " +
            "FROM record r " +
            "INNER JOIN exam e ON r.exam_id = e.exam_id " +
            "WHERE e.exam_end IS NOT NULL " +
            "AND IFNULL(r.record_review_status, 'completed') = 'completed' " +
            "AND e.exam_end >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
            "GROUP BY DATE(e.exam_end) " +
            "ORDER BY DATE(e.exam_end) ASC")
    List<Map<String, Object>> queryDailyAvgScoreInDays();

    Record queryRecordById(@Param("recordId") Integer recordId);

    List<GradingRecord> queryGradingRecords(@Param("gradeId") Integer gradeId,
                                            @Param("classeId") Integer classeId,
                                            @Param("subjectId") Integer subjectId,
                                            @Param("examId") Integer examId,
                                            @Param("ownerTeacherId") Integer ownerTeacherId);

    @Select("select count(*) from record r inner join exam e on r.exam_id = e.exam_id " +
            "where r.record_id = #{recordId} and e.owner_teacher_id = #{teacherId}")
    int countRecordOwnedByTeacher(@Param("recordId") Integer recordId, @Param("teacherId") Integer teacherId);

    List<RecordQuestionScore> queryQuestionScoresByRecordId(@Param("recordId") Integer recordId);

    void saveQuestionScore(RecordQuestionScore score);

    void updateReviewResult(@Param("recordId") Integer recordId,
                            @Param("autoScore") Integer autoScore,
                            @Param("manualScore") Integer manualScore,
                            @Param("recordScore") Integer recordScore,
                            @Param("reviewStatus") String reviewStatus);

    List<Grade> queryRecordFilterGrades(@Param("ownerTeacherId") Integer ownerTeacherId);

    List<Classe> queryRecordFilterClasses(@Param("gradeId") Integer gradeId,
                                          @Param("ownerTeacherId") Integer ownerTeacherId);

    List<Subject> queryRecordFilterSubjects(@Param("gradeId") Integer gradeId,
                                            @Param("classeId") Integer classeId,
                                            @Param("ownerTeacherId") Integer ownerTeacherId);

    List<RecordExamSummary> queryRecordExamSummaries(@Param("gradeId") Integer gradeId,
                                                     @Param("classeId") Integer classeId,
                                                     @Param("subjectId") Integer subjectId,
                                                     @Param("examId") Integer examId,
                                                     @Param("ownerTeacherId") Integer ownerTeacherId);

    List<RecordExamSummary> queryRecordExamOptions(@Param("gradeId") Integer gradeId,
                                                   @Param("classeId") Integer classeId,
                                                   @Param("subjectId") Integer subjectId,
                                                   @Param("ownerTeacherId") Integer ownerTeacherId);

    List<GradingRecord> queryExamRecords(@Param("examId") Integer examId,
                                         @Param("ownerTeacherId") Integer ownerTeacherId);
}
