package com.zhao.quiz.controller;

import com.zhao.quiz.domain.ClaAcc;
import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Exam;
import com.zhao.quiz.domain.GradingRecord;
import com.zhao.quiz.domain.QuestionPaper;
import com.zhao.quiz.domain.Record;
import com.zhao.quiz.domain.RecordExamSummary;
import com.zhao.quiz.domain.RecordExam;
import com.zhao.quiz.domain.Student;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.service.ClasseService;
import com.zhao.quiz.service.ExamService;
import com.zhao.quiz.service.PaperService;
import com.zhao.quiz.service.RecordService;
import com.zhao.quiz.service.TeacherScopeService;
import com.zhao.quiz.util.RecordAnswerCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/record")
public class RecordController {
    @Autowired
    private RecordService recordService;
    @Autowired
    private PaperService paperService;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private TeacherScopeService teacherScopeService;
    @Autowired
    private ExamService examService;

    @RequestMapping("/getAllRecord")
    public String getAllRecord(Integer gradeId, Integer classeId, Integer subjectId, Integer examId,
                               Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher == null) {
            return "redirect:/backLogin";
        }
        Integer ownerTeacherId = teacherScopeService.isAdmin(teacher) ? null : teacher.getTeacherId();
        Integer selectedGradeId = normalize(gradeId);
        Integer selectedClasseId = normalize(classeId);
        Integer selectedSubjectId = normalize(subjectId);
        Integer selectedExamId = normalize(examId);

        model.addAttribute("grades", recordService.queryRecordFilterGrades(ownerTeacherId));
        model.addAttribute("classes", recordService.queryRecordFilterClasses(selectedGradeId, ownerTeacherId));
        model.addAttribute("subjects", recordService.queryRecordFilterSubjects(selectedGradeId, selectedClasseId, ownerTeacherId));
        model.addAttribute("examOptions", recordService.queryRecordExamOptions(selectedGradeId, selectedClasseId, selectedSubjectId, ownerTeacherId));
        model.addAttribute("examSummaries", recordService.queryRecordExamSummaries(selectedGradeId, selectedClasseId, selectedSubjectId, selectedExamId, ownerTeacherId));
        model.addAttribute("gradeId", selectedGradeId);
        model.addAttribute("classeId", selectedClasseId);
        model.addAttribute("subjectId", selectedSubjectId);
        model.addAttribute("examId", selectedExamId);
        return "record/RecordList";
    }

    @RequestMapping("/deleteRecore/{id}")
    public String deleteRecore(@PathVariable("id") Integer id) {
        recordService.deleteById(id);
        return "redirect:/record/getAllRecord";
    }

    @RequestMapping("/exam/{examId}")
    public String examRecords(@PathVariable("examId") Integer examId, Model model, HttpSession session) {
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher == null) {
            return "redirect:/backLogin";
        }
        if (!canAccessExam(teacher, examId)) {
            return "redirect:/record/getAllRecord";
        }

        Integer ownerTeacherId = teacherScopeService.isAdmin(teacher) ? null : teacher.getTeacherId();
        List<RecordExamSummary> summaries = recordService.queryRecordExamSummaries(null, null, null, examId, ownerTeacherId);
        if (summaries == null || summaries.isEmpty()) {
            return "redirect:/record/getAllRecord";
        }
        List<GradingRecord> records = recordService.queryExamRecords(examId, ownerTeacherId);
        model.addAttribute("summary", summaries.get(0));
        model.addAttribute("records", records);
        return "record/examRecords";
    }

    @RequestMapping("/toShowExamHist/{id}")
    public String toShowExamHist(@PathVariable("id") Integer id, Model model, HttpSession session) {
        Student student = (Student) session.getAttribute("loger");
        if (student != null && recordService.queryCountByRecordAndStudent(id, student.getStudentId()) == 0) {
            return "redirect:/exam/toHist/" + student.getStudentId();
        }
        Teacher teacher = teacherScopeService.currentTeacher(session);
        if (teacher != null && !teacherScopeService.isAdmin(teacher)
                && recordService.countRecordOwnedByTeacher(id, teacher.getTeacherId()) == 0) {
            return "redirect:/record/getAllRecord";
        }

        Integer paperId = recordService.queryByRecordId(id);
        String answers = recordService.queryAnsByRecordId(id);
        if (paperId == null || answers == null) {
            return student != null ? "redirect:/exam/toHist/" + student.getStudentId() : "redirect:/record/getAllRecord";
        }

        List<QuestionPaper> questionPapers = paperService.paperQueryALlQuestionByIdOrderByType(paperId);
        List<String> ans = RecordAnswerCodec.decodeAndPad(answers, questionPapers == null ? 0 : questionPapers.size());
        Record record = recordService.queryRecordById(id);
        model.addAttribute("record", record);
        model.addAttribute("questionPapers", questionPapers);
        model.addAttribute("ans", ans);
        return "record/showExamHist";
    }

    private boolean canAccessExam(Teacher teacher, Integer examId) {
        if (teacher == null || examId == null) {
            return false;
        }
        if (teacherScopeService.isAdmin(teacher)) {
            return true;
        }
        Exam exam = examService.getExamById(examId);
        return exam != null
                && exam.getOwnerTeacherId() != null
                && exam.getOwnerTeacherId().equals(teacher.getTeacherId());
    }

    private Integer normalize(Integer value) {
        return value == null || value <= 0 ? null : value;
    }

    @RequestMapping("/showClaAcc")
    public String showClaAcc(Model model) {
        List<Record> records = recordService.queryAllExam();
        List<ClaAcc> claAccRes = new ArrayList<>();

        if (records == null) {
            model.addAttribute("claAccRes", claAccRes);
            return "record/claAcc";
        }

        for (Record rec : records) {
            int paperId = rec.getPaperId();
            int toscore = recordService.queryToscore(paperId);
            String examName = rec.getRecordName();
            List<Classe> classes = recordService.queryAllClass(examName);

            if (classes == null) {
                continue;
            }

            for (Classe classe : classes) {
                if (classe == null) continue;
                int claId = classe.getClasseId();
                Classe claName = classeService.queryClaNameById(claId);
                if (claName == null) {
                    continue;
                }
                RecordExam recordExam = new RecordExam();
                recordExam.setClaId(claId);
                recordExam.setExaName(examName);
                recordExam.setToscore(toscore * 0.6);

                int allScore = recordService.queryAllScore(recordExam);
                int accScore = recordService.queryAccScore(recordExam);
                double acc = allScore == 0 ? 0.0 : (double) Math.round(((double) accScore / allScore) * 100) / 100;

                ClaAcc claAcc = new ClaAcc();
                claAcc.setExamName(examName);
                claAcc.setClaName(claName.getClasseName());
                claAcc.setToscPer(allScore);
                claAcc.setAcscPer(accScore);
                claAcc.setAcc(acc);
                claAccRes.add(claAcc);
            }
        }

        model.addAttribute("claAccRes", claAccRes);
        return "record/claAcc";
    }
}
