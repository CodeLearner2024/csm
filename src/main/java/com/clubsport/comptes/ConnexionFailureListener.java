package com.clubsport.comptes;

import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.stereotype.Component;

@Component
public class ConnexionFailureListener implements
        ApplicationListener<AuthenticationFailureBadCredentialsEvent> {

    private final UtilisateurService utilisateurService;

    public ConnexionFailureListener(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    @Override
    public void onApplicationEvent(AuthenticationFailureBadCredentialsEvent event) {
        Object principal = event.getAuthentication().getPrincipal();
        if (principal instanceof String username) {
            utilisateurService.enregistrerEchecConnexion(username);
        }
    }
}
