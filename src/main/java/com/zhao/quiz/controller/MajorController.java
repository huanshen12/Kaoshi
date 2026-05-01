package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.domain.Major;
import com.zhao.quiz.domain.MajorSubjectPlan;
import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.service.GradeService;
import com.zhao.quiz.service.MajorService;
import com.zhao.quiz.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/major")
public class MajorController {

    @Autowired
    private MajorService majorService;
    @Autowired
    private GradeService gradeService;
    @Autowired
    private SubjectService subjectService;

    @RequestMapping("/getAll")
    public String getAll(Model model) {
        model.addAttribute("majors", majorService.getAll());
        return "major/majorList";
    }

    @RequestMapping("/toAdd")
    public String toAdd() {
        return "major/majorAdd";
    }

    @RequestMapping("/add")
    public String add(Major major) {
        if (major.getIsActive() == null) {
            major.setIsActive(1);
        }
        majorService.add(major);
        return "redirect:/major/getAll";
    }

    @RequestMapping("/toEdit/{id}")
    public String toEdit(@PathVariable("id") Integer id, Model model) {
        model.addAttribute("major", majorService.getById(id));
        return "major/majorAdd";
    }

    @RequestMapping("/edit")
    public String edit(Major major) {
        majorService.update(major);
        return "redirect:/major/getAll";
    }

    @RequestMapping("/delete/{id}")
    public String delete(@PathVariable("id") Integer id) {
        majorService.delete(id);
        return "redirect:/major/getAll";
    }

    @RequestMapping("/toSubjects/{id}")
    public String toSubjects(@PathVariable("id") Integer id, Model model) {
        Major major = majorService.getById(id);
        if (major == null) {
            return "redirect:/major/getAll";
        }
        List<MajorSubjectPlan> plans = new ArrayList<>();
        List<Grade> grades = gradeService.getActive();
        for (Grade grade : grades) {
            MajorSubjectPlan plan = new MajorSubjectPlan();
            plan.setGrade(grade);
            plan.setSubjectIds(majorService.querySubjectIdsByMajorAndGrade(id, grade.getGradeId()));
            plans.add(plan);
        }
        List<Subject> subjects = subjectService.getActive();
        model.addAttribute("major", major);
        model.addAttribute("plans", plans);
        model.addAttribute("subjects", subjects);
        return "major/majorSubjects";
    }

    @RequestMapping("/saveSubjects")
    public String saveSubjects(Integer majorId, HttpServletRequest request) {
        if (majorId == null) {
            return "redirect:/major/getAll";
        }
        List<Grade> grades = gradeService.getActive();
        for (Grade grade : grades) {
            String[] values = request.getParameterValues("subjectIds_" + grade.getGradeId());
            majorService.saveMajorGradeSubjects(majorId, grade.getGradeId(), toIntegerList(values));
        }
        return "redirect:/major/getAll";
    }

    private List<Integer> toIntegerList(String[] values) {
        if (values == null || values.length == 0) {
            return Collections.emptyList();
        }
        List<Integer> result = new ArrayList<>();
        for (String value : values) {
            try {
                result.add(Integer.parseInt(value));
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }
}
