package com.zhao.quiz.controller;

import com.zhao.quiz.domain.*;
import com.zhao.quiz.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class LoginController {
    private static final Logger log = LoggerFactory.getLogger(LoginController.class);
    
    @Autowired
    private StudentService studentService;
    @Autowired
    private TeacherService teacherService;
    @Autowired
    private QuestionService questionService;
    @Autowired
    private PaperService paperService;
    @Autowired
    private ClasseService classeService;
    @Autowired
    private RecordService recordService;
    @Autowired
    private ExamService examService;
    @Autowired
    private GradeService gradeService;
    @RequestMapping("/")
    public String view(Model model){
        //查询所有用户
        int teas=teacherService.queryCountAll();
        int stus=studentService.queryCOuntALlstu();
        int alllogers=teas+stus;
        //统计试题
        int allQues=questionService.queryCountAllQues();
        //统计试卷
        int allPaps=paperService.queryCountALlPaps();
        model.addAttribute("allPaps",allPaps);
        model.addAttribute("allQues",allQues);
        model.addAttribute("alllogers",alllogers);
        return "stage/prexam";
    }
    //后台切换到前台登录
    @RequestMapping("/foreLogin")
    public String foreLogin(){
        return "stage/login";
    }
    //前台切换到后台登录
    @RequestMapping("/backLogin")
    public String backLogin(){
        return "stage/loginx";
    }

    //后台教师登录验证
    @ResponseBody
    @RequestMapping("/backLogin/check")
    public Object backCheck(Teacher teacher, HttpServletRequest request){
        AjaxResult result=new AjaxResult();
        HttpSession session=request.getSession();
        Teacher teac=teacherService.check(teacher);
        if(teac!=null){
            session.setAttribute("logerd",teac);
            result.setSuccess(true);
        }else {
            result.setSuccess(false);
        }
        return result;
    }

    @RequestMapping("/index")
    public String index(Model model){
        //查询所有用户
        int teas=teacherService.queryCountAll();
        int stus=studentService.queryCOuntALlstu();
        int alllogers=teas+stus;
        //统计试题
        int allQues=questionService.queryCountAllQues();
        //统计试卷
        int allPaps=paperService.queryCountALlPaps();
        List<Record> ScoreHStu=recordService.queryRankScoreRecord();
        List<Record> AccHStu=recordService.queryRankAccRecord();
        model.addAttribute("ScoreHStu",ScoreHStu);
        model.addAttribute("AccHStu",AccHStu);
        model.addAttribute("allPaps",allPaps);
        model.addAttribute("allQues",allQues);
        model.addAttribute("alllogers",alllogers);
        return "index";
    }

    //前台学生登录考试
    @ResponseBody
    @RequestMapping("/foreCheck/check")
    public Object foreCheck(Student student, HttpServletRequest request){
        AjaxResult result=new AjaxResult();
        HttpSession session=request.getSession();
        Student stud=studentService.check(student);
        if(stud!=null){
            Student fullStudent = studentService.getStudentById(stud.getStudentId());
            session.setAttribute("loger",fullStudent != null ? fullStudent : stud);
            result.setSuccess(true);
        }else {
            result.setSuccess(false);
        }
        return result;
    }
    //前台登录到展示页面
    @RequestMapping("/indexprexam")
    public String indexprexam(HttpSession session, Model model){
        Student student = (Student) session.getAttribute("loger");
        if (student != null) {
            Student fullStudent = studentService.getStudentById(student.getStudentId());
            if (fullStudent != null) {
                session.setAttribute("loger", fullStudent);
                student = fullStudent;
            }
        }
        if (student == null) {
            return "redirect:/foreLogin";
        }

        List<Integer> submittedExamIds = recordService.querySubmittedExamIds(student.getStudentId());
        List<Exam> allExam = examService.getAllS();
        List<Exam> myExam = new ArrayList<>();
        Date now = new Date();
        LocalDate today = LocalDate.now();
        int todayExamCount = 0;
        for (Exam exam : allExam) {
            if (!examService.canStudentAccessExam(exam.getExamId(), student.getClasseId())) {
                continue;
            }
            if (submittedExamIds.contains(exam.getExamId())) {
                continue;
            }
            if (exam.getExamEnd() != null && now.after(exam.getExamEnd())) {
                continue;
            }
            myExam.add(exam);
            if (exam.getExamBegin() != null) {
                LocalDate examDate = new java.sql.Date(exam.getExamBegin().getTime()).toLocalDate();
                if (today.equals(examDate)) {
                    todayExamCount++;
                }
            }
        }
        myExam.sort(Comparator.comparing(Exam::getExamBegin, Comparator.nullsLast(Comparator.naturalOrder())));

        Exam upcomingExam = null;
        if (!myExam.isEmpty()) {
            upcomingExam = myExam.get(0);
        }

        boolean hasTodayExam = todayExamCount > 0;
        boolean canEnterNow = false;
        if (upcomingExam != null && upcomingExam.getExamBegin() != null && upcomingExam.getExamEnd() != null) {
            canEnterNow = !now.before(upcomingExam.getExamBegin()) && !now.after(upcomingExam.getExamEnd());
        }

        model.addAttribute("hasTodayExam", hasTodayExam);
        model.addAttribute("todayExamCount", todayExamCount);
        model.addAttribute("upcomingExam", upcomingExam);
        model.addAttribute("canEnterNow", canEnterNow);
        model.addAttribute("nowTs", now.getTime());
        return "stage/prexamed";
    }

    //退出系统
    @RequestMapping(value = {"*/logout","/logout","teacher/logout"})
    public String logout(HttpSession session) {
        //session里可能不止存放一个数据，移除麻烦，所以让其失效跟直接
        session.invalidate();
        return "redirect:/";
    }

    //学生注册
    //去添加页面
    @RequestMapping("/prexam/toAddStudent")
    public String toAddStudent(Model model){
        log.info("toAddStudent method called");
        List<Classe> allClasees = classeService.getAll();
        log.info("allClasees size: {}", allClasees.size());
        model.addAttribute("allClasees",allClasees);
        List<Grade> grades = gradeService.getActive();
        log.info("grades size: {}", grades.size());
        model.addAttribute("grades", grades);
        return "stage/studentAdd";
    }
    //添加具体操作
    @RequestMapping("/prexam/AddStudent")
    public String AddStudent(Student student){
        if (student.getGradeId() != null && student.getGradeId() > 0) {
            Grade grade = gradeService.getById(student.getGradeId());
            if (grade != null) {
                student.setStudentGrade(grade.getGradeName());
            }
        } else if ((student.getStudentGrade() == null || student.getStudentGrade().trim().isEmpty()) && student.getClasseId() > 0) {
            Classe classe = classeService.getClasseById(student.getClasseId());
            if (classe != null) {
                student.setStudentGrade(classe.getClasseGrade());
            }
        }
        studentService.AddStudent(student);
        return "redirect:/foreLogin";
    }
    @RequestMapping("/zhao")
    public String zhao(){
        return "stage/zhao";
    }

    @ResponseBody
    @RequestMapping("/api/dashboard/home")
    public Object homeDashboardData() {
        int teacherCount = teacherService.queryCountAll();
        int studentCount = studentService.queryCOuntALlstu();
        int registeredUsers = teacherCount + studentCount;
        int questionCount = questionService.queryCountAllQues();
        int paperCount = paperService.queryCountALlPaps();
        int activeExamCount = examService.getAll().size();

        List<Map<String, Object>> rows = recordService.queryDailyAvgScoreInDays();
        Map<LocalDate, Number> avgByDate = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Object dateObj = row.get("stat_date");
            Object scoreObj = row.get("avg_score");
            LocalDate date = null;
            if (dateObj instanceof java.sql.Date) {
                date = ((java.sql.Date) dateObj).toLocalDate();
            } else if (dateObj instanceof java.util.Date) {
                date = new java.sql.Date(((java.util.Date) dateObj).getTime()).toLocalDate();
            }
            if (date != null && scoreObj instanceof Number) {
                avgByDate.put(date, (Number) scoreObj);
            }
        }

        LocalDate today = LocalDate.now();
        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("MM-dd");
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            labels.add(day.format(labelFmt));
            Number score = avgByDate.get(day);
            values.add(score == null ? 0D : score.doubleValue());
        }

        Map<String, Object> trend = new LinkedHashMap<>();
        trend.put("labels", labels);
        trend.put("values", values);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("registeredUsers", registeredUsers);
        stats.put("questionCount", questionCount);
        stats.put("activeExamCount", activeExamCount);
        stats.put("paperCount", paperCount);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("stats", stats);
        data.put("trend", trend);
        return data;
    }
}
