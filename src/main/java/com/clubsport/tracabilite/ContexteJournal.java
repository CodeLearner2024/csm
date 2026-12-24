package com.clubsport.tracabilite;

import jakarta.servlet.http.HttpServletRequest;

public record ContexteJournal(String utilisateur, String adresseIp, String userAgent) {

    public static ContexteJournal depuis(HttpServletRequest request, String utilisateur) {
        return new ContexteJournal(
                utilisateur,
                request.getRemoteAddr(),
                request.getHeader("User-Agent"));
    }
}
