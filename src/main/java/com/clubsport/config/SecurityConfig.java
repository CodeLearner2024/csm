package com.clubsport.config;

import com.clubsport.comptes.RoleUtilisateur;
import com.clubsport.comptes.Utilisateur;

import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    @Profile("dev")
    @Order(Ordered.HIGHEST_PRECEDENCE)
    SecurityFilterChain h2ConsoleSecurityFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher(PathRequest.toH2Console());
        http.authorizeHttpRequests(authorize -> authorize.anyRequest().hasRole("ADMIN"));
        http.csrf(AbstractHttpConfigurer::disable);
        http.headers(headers -> headers.frameOptions(FrameOptionsConfig::sameOrigin));
        http.exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login")));
        return http.build();
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 1)
    SecurityFilterChain applicationSecurityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/login", "/css/**", "/images/**").permitAll()
                .requestMatchers("/mon-espace", "/mon-espace/**").hasRole("MEMBRE")
                .requestMatchers("/tracabilite", "/tracabilite/**").hasRole("SUPER_ADMIN")
                .anyRequest().hasRole("ADMIN"));
        http.formLogin(form -> form
                .loginPage("/login")
                .successHandler((request, response, authentication) -> {
                    String destination = "/";
                    if (authentication.getPrincipal() instanceof Utilisateur utilisateur) {
                        destination = utilisateur.isChangementMotDePasseObligatoire()
                                ? "/mon-espace/mot-de-passe"
                                : "/mon-espace";
                    }
                    response.sendRedirect(request.getContextPath() + destination);
                })
                .permitAll());
        return http.build();
    }
}
