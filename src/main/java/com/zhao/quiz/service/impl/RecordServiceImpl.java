package com.zhao.quiz.service.impl;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.GradingRecord;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.domain.RecordExam;
import com.zhao.quiz.domain.RecordExamSummary;
import com.zhao.quiz.domain.RecordQuestionScore;
import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.domain.Toscore;
import com.zhao.quiz.mapper.RecordMapper;
import com.zhao.quiz.service.RecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class RecordServiceImpl implements RecordService {
    @Autowired
    private RecordMapper recordMapper;

    @Override
    public void addRecord(Record record) {
        recordMapper.addRecord(record);
    }

    @Override
    public List<Record> queryAll() {
        return recordMapper.queryAll();
    }

    @Override
    public void deleteById(Integer id) {
        recordMapper.deleteById(id);
    }

    @Override
    public List<Record> queryAllExamById(Integer id) {
        return recordMapper.queryAllExamById(id);
    }

    @Override
    public Integer queryByRecordId(Integer id) {
        return recordMapper.queryByRecordId(id);
    }

    @Override
    public String queryAnsByRecordId(Integer id) {
        return recordMapper.queryAnsByRecordId(id);
    }

    @Override
    public int queryCountByStudentAndPaper(Integer studentId, Integer paperId) {
        return recordMapper.queryCountByStudentAndPaper(studentId, paperId);
    }

    @Override
    public int queryCountByStudentAndExam(Integer studentId, Integer examId) {
        return recordMapper.queryCountByStudentAndExam(studentId, examId);
    }

    @Override
    public List<Integer> querySubmittedExamIds(Integer studentId) {
        return recordMapper.querySubmittedExamIds(studentId);
    }

    @Override
    public int queryCountByRecordAndStudent(Integer recordId, Integer studentId) {
        return recordMapper.queryCountByRecordAndStudent(recordId, studentId);
    }

    @Override
    public List<Record> queryRankScoreRecord() {
        return recordMapper.queryRankScoreRecord();
    }

    @Override
    public List<Record> queryRankAccRecord() {
        return recordMapper.queryRankAccRecord();
    }

    @Override
    public List<Record> queryAllExam() {
        return recordMapper.queryAllExam();
    }

    @Override
    public List<Classe> queryAllClass(String exaName) {
        return recordMapper.queryAllClass(exaName);
    }

    @Override
    public int queryAllScore(RecordExam recordExam) {
        return recordMapper.queryAllScore(recordExam);
    }

    @Override
    public int queryAccScore(RecordExam recordExam) {
        return recordMapper.queryAccScore(recordExam);
    }

    @Override
    public void AddToScore(Toscore toscore) {
        recordMapper.AddToScore(toscore);
    }

    @Override
    public int queryBooleanToscore(Integer paperId) {
        return recordMapper.queryBooleanToscore(paperId);
    }

    @Override
    public int queryToscore(int paperId) {
        return recordMapper.queryToscore(paperId);
    }

    @Override
    public List<Map<String, Object>> queryDailyAvgScoreInDays() {
        return recordMapper.queryDailyAvgScoreInDays();
    }

    @Override
    public Record queryRecordById(Integer recordId) {
        return recordMapper.queryRecordById(recordId);
    }

    @Override
    public List<GradingRecord> queryGradingRecords(Integer gradeId, Integer classeId, Integer subjectId, Integer examId, Integer ownerTeacherId) {
        return recordMapper.queryGradingRecords(gradeId, classeId, subjectId, examId, ownerTeacherId);
    }

    @Override
    public int countRecordOwnedByTeacher(Integer recordId, Integer teacherId) {
        return recordMapper.countRecordOwnedByTeacher(recordId, teacherId);
    }

    @Override
    public List<RecordQuestionScore> queryQuestionScoresByRecordId(Integer recordId) {
        return recordMapper.queryQuestionScoresByRecordId(recordId);
    }

    @Override
    public void saveQuestionScore(RecordQuestionScore score) {
        recordMapper.saveQuestionScore(score);
    }

    @Override
    public void updateReviewResult(Integer recordId, Integer autoScore, Integer manualScore, Integer recordScore, String reviewStatus) {
        recordMapper.updateReviewResult(recordId, autoScore, manualScore, recordScore, reviewStatus);
    }

    @Override
    public List<Grade> queryRecordFilterGrades(Integer ownerTeacherId) {
        return recordMapper.queryRecordFilterGrades(ownerTeacherId);
    }

    @Override
    public List<Classe> queryRecordFilterClasses(Integer gradeId, Integer ownerTeacherId) {
        return recordMapper.queryRecordFilterClasses(gradeId, ownerTeacherId);
    }

    @Override
    public List<Subject> queryRecordFilterSubjects(Integer gradeId, Integer classeId, Integer ownerTeacherId) {
        return recordMapper.queryRecordFilterSubjects(gradeId, classeId, ownerTeacherId);
    }

    @Override
    public List<RecordExamSummary> queryRecordExamSummaries(Integer gradeId, Integer classeId, Integer subjectId, Integer examId, Integer ownerTeacherId) {
        return recordMapper.queryRecordExamSummaries(gradeId, classeId, subjectId, examId, ownerTeacherId);
    }

    @Override
    public List<RecordExamSummary> queryRecordExamOptions(Integer gradeId, Integer classeId, Integer subjectId, Integer ownerTeacherId) {
        return recordMapper.queryRecordExamOptions(gradeId, classeId, subjectId, ownerTeacherId);
    }

    @Override
    public List<GradingRecord> queryExamRecords(Integer examId, Integer ownerTeacherId) {
        return recordMapper.queryExamRecords(examId, ownerTeacherId);
    }
}
