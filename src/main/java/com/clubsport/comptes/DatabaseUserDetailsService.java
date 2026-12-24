package com.clubsport.comptes;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;
    private final String superAdminPassword;

    public DatabaseUserDetailsService(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder,
            @Value("${club.admin.username:admin}") String adminUsername,
            @Value("${club.admin.password}") String adminPassword,
            @Value("${SADMIN_PASSWORD:}") String superAdminPassword) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.superAdminPassword = superAdminPassword;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if ("sadmin".equals(username)) {
            if (superAdminPassword.isBlank()) {
                throw new UsernameNotFoundException("Compte introuvable.");
            }
            return User.withUsername("sadmin")
                    .password(passwordEncoder.encode(superAdminPassword))
                    .authorities("ROLE_ADMIN", "ROLE_SUPER_ADMIN")
                    .build();
        }
        if (adminUsername.equals(username)) {
            return User.withUsername(adminUsername)
                    .password(passwordEncoder.encode(adminPassword))
                    .roles(RoleUtilisateur.ADMIN.name())
                    .build();
        }
        return utilisateurRepository.findByEmailIgnoreCase(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable."));
    }
}
