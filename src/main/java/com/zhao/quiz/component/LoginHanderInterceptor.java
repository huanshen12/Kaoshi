package com.zhao.quiz.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Configuration
public class LoginHanderInterceptor implements HandlerInterceptor {
    private static final Logger log = LoggerFactory.getLogger(LoginHanderInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestPath = request.getRequestURI();
        log.info("Interceptor processing: {}", requestPath);
        
        Object student = request.getSession().getAttribute("loger");
        Object teacher = request.getSession().getAttribute("logerd");

        if (student == null && teacher == null) {
            log.info("No user logged in, redirecting to home");
            response.sendRedirect(request.getContextPath() + "/");
            return false;
        }

        if (teacher != null) {
            log.info("Teacher logged in, allowing access");
            return true;
        }

        String contextPath = request.getContextPath();
        String path = requestPath.substring(contextPath.length());

        if (isStudentNotAllowedPath(path)) {
            log.info("Student not allowed to access: {}, redirecting to indexprexam", path);
            response.sendRedirect(contextPath + "/indexprexam");
            return false;
        }

        log.info("Student allowed to access: {}", path);
        return true;
    }

    private boolean isStudentNotAllowedPath(String requestPath) {
        if (requestPath.startsWith("/prexam/toAddStudent") || requestPath.startsWith("/prexam/AddStudent")) {
            return true;
        }
        if (requestPath.startsWith("/foreLogin") || requestPath.startsWith("/backLogin")) {
            return true;
        }
        return !isStudentAllowedPath(requestPath);
    }

    private boolean isStudentAllowedPath(String requestPath) {
        return "/indexprexam".equals(requestPath)
                || "/exam/toExam".equals(requestPath)
                || "/exam/toHome".equals(requestPath)
                || "/exam/submitExam".equals(requestPath)
                || "/exam/heartbeat".equals(requestPath)
                || "/logout".equals(requestPath)
                || "/student/profile".equals(requestPath)
                || "/student/updateProfile".equals(requestPath)
                || "/analytics/student/profile".equals(requestPath)
                || "/analytics/student/data".equals(requestPath)
                || requestPath.startsWith("/exam/toHist/")
                || requestPath.startsWith("/exam/toDoExam/")
                || requestPath.startsWith("/record/toShowExamHist/");
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    }
}
