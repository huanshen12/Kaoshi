package com.zhao.quiz.config;

import com.zhao.quiz.component.LoginHanderInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private LoginHanderInterceptor loginHanderInterceptor;

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.setUseSuffixPatternMatch(false);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginHanderInterceptor)
                .addPathPatterns("/**")
                // Public routes
                .excludePathPatterns("/")
                .excludePathPatterns("/index.html")
                .excludePathPatterns("/foreLogin")
                .excludePathPatterns("/backLogin")
                .excludePathPatterns("/backLogin/check")
                .excludePathPatterns("/foreCheck/check")
                .excludePathPatterns("/prexam/toAddStudent")
                .excludePathPatterns("/prexam/AddStudent")
                .excludePathPatterns("/api/dashboard/home")
                .excludePathPatterns("/error")
                // Static resources
                .excludePathPatterns("/webjars/**")
                .excludePathPatterns("/assets/**")
                .excludePathPatterns("/static/**")
                .excludePathPatterns("/asserts/**")
                .excludePathPatterns("/favicon.ico");
    }
}
