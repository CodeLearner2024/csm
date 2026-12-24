package com.clubsport.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
public class MemberSpaceWebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ChangementMotDePasseInterceptor())
                .addPathPatterns("/mon-espace", "/mon-espace/**")
                .excludePathPatterns("/mon-espace/mot-de-passe");
    }
}
