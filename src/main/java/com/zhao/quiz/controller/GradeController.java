package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Grade;
import com.zhao.quiz.service.GradeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
@RequestMapping("/grade")
public class GradeController {

    @Autowired
    private GradeService gradeService;

    @RequestMapping("/getAll")
    public String getAll(Model model) {
        List<Grade> grades = gradeService.getAll();
        model.addAttribute("grades", grades);
        return "grade/gradeList";
    }

    @RequestMapping("/toAdd")
    public String toAdd() {
        return "grade/gradeAdd";
    }

    @RequestMapping("/add")
    public String add(Grade grade) {
        grade.setIsActive(1);
        gradeService.add(grade);
        return "redirect:/grade/getAll";
    }

    @RequestMapping("/toEdit/{id}")
    public String toEdit(@PathVariable("id") int gradeId, Model model) {
        Grade grade = gradeService.getById(gradeId);
        model.addAttribute("grade", grade);
        return "grade/gradeEdit";
    }

    @RequestMapping("/edit")
    public String edit(Grade grade) {
        gradeService.update(grade);
        return "redirect:/grade/getAll";
    }

    @RequestMapping("/delete/{id}")
    public String delete(@PathVariable("id") int gradeId) {
        gradeService.delete(gradeId);
        return "redirect:/grade/getAll";
    }

    @RequestMapping("/getActive")
    @ResponseBody
    public List<Grade> getActive() {
        return gradeService.getActive();
    }
}
