package com.clubsport.config;

import com.clubsport.comptes.Utilisateur;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;

public class ChangementMotDePasseInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.getPrincipal() instanceof Utilisateur utilisateur
                && utilisateur.isChangementMotDePasseObligatoire()) {
            String allowedPath = request.getContextPath() + "/mon-espace/mot-de-passe";
            if (!request.getRequestURI().equals(allowedPath)) {
                response.sendRedirect(allowedPath);
                return false;
            }
        }
        return true;
    }
}
