package com.clubsport.comptes;

import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

@Component
public class ConnexionSuccessListener implements ApplicationListener<AuthenticationSuccessEvent> {

    private final UtilisateurService utilisateurService;

    public ConnexionSuccessListener(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    @Override
    public void onApplicationEvent(AuthenticationSuccessEvent event) {
        if (event.getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_MEMBRE"))) {
            utilisateurService.reinitialiserEchecsConnexion(event.getAuthentication().getName());
        }
    }
}
