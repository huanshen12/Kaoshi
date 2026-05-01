package com.zhao.quiz.controller;

import com.zhao.quiz.domain.Subject;
import com.zhao.quiz.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
@RequestMapping("/subject")
public class SubjectController {

    @Autowired
    private SubjectService subjectService;

    @RequestMapping("/getAll")
    public String getAll(Model model) {
        List<Subject> subjects = subjectService.getAll();
        model.addAttribute("subjects", subjects);
        return "subject/subjectList";
    }

    @RequestMapping("/toAdd")
    public String toAdd() {
        return "subject/subjectAdd";
    }

    @RequestMapping("/add")
    public String add(Subject subject) {
        subject.setIsActive(1);
        subjectService.add(subject);
        return "redirect:/subject/getAll";
    }

    @RequestMapping("/toEdit/{id}")
    public String toEdit(@PathVariable("id") int subjectId, Model model) {
        Subject subject = subjectService.getById(subjectId);
        model.addAttribute("subject", subject);
        return "subject/subjectEdit";
    }

    @RequestMapping("/edit")
    public String edit(Subject subject) {
        subjectService.update(subject);
        return "redirect:/subject/getAll";
    }

    @RequestMapping("/delete/{id}")
    public String delete(@PathVariable("id") int subjectId) {
        subjectService.delete(subjectId);
        return "redirect:/subject/getAll";
    }

    @RequestMapping("/getActive")
    @ResponseBody
    public List<Subject> getActive() {
        return subjectService.getActive();
    }
}
