package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.Student;
import com.zhao.quiz.mapper.ClasseMapper;
import com.zhao.quiz.service.GradeService;
import com.zhao.quiz.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/student")
public class StudentController {
    @Autowired
    private ClasseMapper classeMapper;
    @Autowired
    private StudentService studentService;
    @Autowired
    private GradeService gradeService;
//查看所有学生
    @RequestMapping("/getAllStudent")
    public String getAllStudent(Model model){
        List<Student> students = studentService.getAll();
        model.addAttribute("students",students);
        return "student/studentList";
    }

//修改编辑功能,先获取该id得学生信息
    @RequestMapping("/{id}")
    public String updateStudent(@PathVariable("id") Integer id,Model model){
        Student student=studentService.getStudentById(id);
        List<Classe> classes = classeMapper.queryAll();
        model.addAttribute("classes",classes);
        List<Grade> grades = gradeService.getActive();
        model.addAttribute("grades", grades);
        model.addAttribute("student",student);
        return "student/studentEdit";
    }
//更改学生信息
    @RequestMapping("/editStudent")
    public String EditStudent(Student student){
        if (student.getGradeId() != null && student.getGradeId() > 0) {
            Grade grade = gradeService.getById(student.getGradeId());
            if (grade != null) {
                student.setStudentGrade(grade.getGradeName());
            }
        }
        studentService.EditStudent(student);
        return "redirect:/student/getAllStudent";
    }
//删除学生
    @RequestMapping("/deleteStudent/{id}")
    public String deleteStudent(@PathVariable("id") Integer id){
        studentService.deleteById(id);
        return "redirect:/student/getAllStudent";
    }

    @RequestMapping("/profile")
    public String profile(Model model, HttpSession session) {
        Student loginStudent = (Student) session.getAttribute("loger");
        if (loginStudent == null) {
            return "redirect:/foreLogin";
        }
        Student student = studentService.getStudentById(loginStudent.getStudentId());
        model.addAttribute("studentProfile", student == null ? loginStudent : student);
        List<Classe> classes = classeMapper.queryAll();
        model.addAttribute("classes", classes);
        List<Grade> grades = gradeService.getActive();
        model.addAttribute("grades", grades);
        return "stage/studentProfile";
    }

    @RequestMapping("/updateProfile")
    @ResponseBody
    public Map<String, Object> updateProfile(Student student, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Student loginStudent = (Student) session.getAttribute("loger");
        if (loginStudent == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }
        Student existing = studentService.getStudentById(loginStudent.getStudentId());
        if (existing == null) {
            result.put("success", false);
            result.put("message", "用户不存在");
            return result;
        }
        existing.setStudentName(student.getStudentName());
        existing.setStudentEmail(student.getStudentEmail());
        if (student.getGradeId() != null && student.getGradeId() > 0) {
            Grade grade = gradeService.getById(student.getGradeId());
            if (grade != null) {
                existing.setStudentGrade(grade.getGradeName());
                existing.setGradeId(student.getGradeId());
            }
        }
        if (student.getClasseId() > 0) {
            existing.setClasseId(student.getClasseId());
        }
        studentService.EditStudent(existing);
        session.setAttribute("loger", existing);
        result.put("success", true);
        result.put("message", "保存成功");
        return result;
    }
}
