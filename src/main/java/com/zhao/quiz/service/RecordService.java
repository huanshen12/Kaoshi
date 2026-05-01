package com.zhao.quiz.service;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.GradingRecord;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.domain.RecordExamSummary;
import com.zhao.quiz.domain.RecordExam;
import com.zhao.quiz.domain.RecordQuestionScore;
import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.domain.Toscore;

import java.util.List;
import java.util.Map;

public interface RecordService {
    void addRecord(Record record);

    List<Record> queryAll();

    void deleteById(Integer id);

    List<Record> queryAllExamById(Integer id);

    Integer queryByRecordId(Integer id);

    String queryAnsByRecordId(Integer id);

    int queryCountByStudentAndPaper(Integer studentId, Integer paperId);

    int queryCountByStudentAndExam(Integer studentId, Integer examId);

    List<Integer> querySubmittedExamIds(Integer studentId);

    int queryCountByRecordAndStudent(Integer recordId, Integer studentId);

    List<Record> queryRankScoreRecord();

    List<Record> queryRankAccRecord();

    List<Record> queryAllExam();

    List<Classe> queryAllClass(String exaName);

    int queryAllScore(RecordExam recordExam);

    int queryAccScore(RecordExam recordExam);

    void AddToScore(Toscore toscore);

    int queryBooleanToscore(Integer paperId);

    int queryToscore(int paperId);

    List<Map<String, Object>> queryDailyAvgScoreInDays();

    Record queryRecordById(Integer recordId);

    List<GradingRecord> queryGradingRecords(Integer gradeId, Integer classeId, Integer subjectId, Integer examId, Integer ownerTeacherId);

    int countRecordOwnedByTeacher(Integer recordId, Integer teacherId);

    List<RecordQuestionScore> queryQuestionScoresByRecordId(Integer recordId);

    void saveQuestionScore(RecordQuestionScore score);

    void updateReviewResult(Integer recordId, Integer autoScore, Integer manualScore, Integer recordScore, String reviewStatus);

    List<Grade> queryRecordFilterGrades(Integer ownerTeacherId);

    List<Classe> queryRecordFilterClasses(Integer gradeId, Integer ownerTeacherId);

    List<Subject> queryRecordFilterSubjects(Integer gradeId, Integer classeId, Integer ownerTeacherId);

    List<RecordExamSummary> queryRecordExamSummaries(Integer gradeId, Integer classeId, Integer subjectId, Integer examId, Integer ownerTeacherId);

    List<RecordExamSummary> queryRecordExamOptions(Integer gradeId, Integer classeId, Integer subjectId, Integer ownerTeacherId);

    List<GradingRecord> queryExamRecords(Integer examId, Integer ownerTeacherId);
}
