package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Classe;
import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.Major;
import com.zhao.quiz.domain.Teacher;
import com.zhao.quiz.service.ClasseService;
import com.zhao.quiz.service.GradeService;
import com.zhao.quiz.service.MajorService;
import com.zhao.quiz.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/classe")
public class ClasseController {
    @Autowired
    private ClasseService classeService;
    @Autowired
    private TeacherService teacherService;
    @Autowired
    private GradeService gradeService;
    @Autowired
    private MajorService majorService;

    @RequestMapping("/getAllClasse")
    public String getAllClasse(Model model) {
        List<Classe> classes = classeService.getAll();
        model.addAttribute("classes", classes);
        return "classe/classeList";
    }

    @RequestMapping("/toAddClasse")
    public String toAddClasse(Model model) {
        List<Teacher> teachers = teacherService.getAll();
        model.addAttribute("teachers", teachers);
        List<Grade> grades = gradeService.getActive();
        model.addAttribute("grades", grades);
        applyMajorOptions(model);
        return "classe/classeAdd";
    }

    @RequestMapping("/addClasse")
    public String addClasse(Classe classe) {
        if (classe.getGradeId() > 0) {
            Grade grade = gradeService.getById(classe.getGradeId());
            if (grade != null) {
                classe.setClasseGrade(grade.getGradeName());
            }
        }
        if (classe.getMajorId() != null && classe.getMajorId() > 0) {
            Major major = majorService.getById(classe.getMajorId());
            if (major != null) {
                classe.setClasseMajor(major.getMajorName());
            }
        }
        classeService.addClasse(classe);
        return "redirect:/classe/getAllClasse";
    }

    @RequestMapping("/toEditClasse/{id}")
    public String toEditClasse(@PathVariable("id") Integer id, Model model) {
        Classe classe = classeService.getClasseById(id);
        if (classe == null) {
            return "redirect:/classe/getAllClasse";
        }

        List<Teacher> teachers = teacherService.getAll();
        model.addAttribute("teachers", teachers);
        model.addAttribute("classe", classe);
        List<Grade> grades = gradeService.getActive();
        model.addAttribute("grades", grades);
        applyMajorOptions(model);
        return "classe/classeEdit";
    }

    @RequestMapping("/EditClasse")
    public String editClasse(Classe classe) {
        if (classe.getGradeId() > 0) {
            Grade grade = gradeService.getById(classe.getGradeId());
            if (grade != null) {
                classe.setClasseGrade(grade.getGradeName());
            }
        }
        if (classe.getMajorId() != null && classe.getMajorId() > 0) {
            Major major = majorService.getById(classe.getMajorId());
            if (major != null) {
                classe.setClasseMajor(major.getMajorName());
            }
        }
        classeService.editClasse(classe);
        return "redirect:/classe/getAllClasse";
    }

    @RequestMapping("/deleteClasse/{id}")
    public String deleteClasseById(@PathVariable("id") Integer id) {
        classeService.deleteClasseById(id);
        return "redirect:/classe/getAllClasse";
    }

    @RequestMapping("/getAll")
    @ResponseBody
    public List<Classe> getAllClasses(String grade, String major) {
        List<Classe> classes = classeService.getAll();
        List<Classe> filtered = new ArrayList<>();
        String g = trimToNull(grade);
        String m = trimToNull(major);
        for (Classe classe : classes) {
            boolean gradeOk = g == null || g.equals(classe.getClasseGrade());
            boolean majorOk = m == null || m.equals(classe.getClasseMajor());
            if (gradeOk && majorOk) {
                filtered.add(classe);
            }
        }
        return filtered;
    }

    private void applyMajorOptions(Model model) {
        List<Major> majors = majorService.getActive();
        model.addAttribute("majors", majors);
    }

    private String trimToNull(String str) {
        if (str == null || str.trim().isEmpty()) {
            return null;
        }
        return str.trim();
    }
}
