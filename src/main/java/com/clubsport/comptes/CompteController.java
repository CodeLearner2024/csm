package com.clubsport.comptes;

import com.clubsport.PaginationSupport;
import com.clubsport.assistance.AssistanceService;
import com.clubsport.cotisations.CotisationRepository;
import com.clubsport.membres.Membre;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CompteController {

    private final UtilisateurService utilisateurService;
    private final CotisationRepository cotisationRepository;
    private final AssistanceService assistanceService;
    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public CompteController(
            UtilisateurService utilisateurService,
            CotisationRepository cotisationRepository,
            AssistanceService assistanceService) {
        this.utilisateurService = utilisateurService;
        this.cotisationRepository = cotisationRepository;
        this.assistanceService = assistanceService;
    }

    @GetMapping("/mon-espace")
    public String espaceMembre(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int cotisationsPage,
            @RequestParam(defaultValue = "0") int contributionsPage,
            @RequestParam(defaultValue = "0") int evenementsPage,
            Model model) {
        Utilisateur utilisateur = utilisateurService.findByEmail(authentication.getName());
        populateMemberPage(utilisateur, model, cotisationsPage, contributionsPage, evenementsPage);
        return "mon-espace";
    }

    @PostMapping("/mon-espace/profil")
    public String modifierProfil(
            Authentication authentication,
            @Valid @ModelAttribute("profilForm") ProfilMembreForm form,
            BindingResult bindingResult,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response) {
        Utilisateur utilisateur = utilisateurService.findByEmail(authentication.getName());
        boolean emailChange = form.getEmail() != null
                && !utilisateur.getEmail().equalsIgnoreCase(form.getEmail().trim());
        if (emailChange && !utilisateurService.motDePasseActuelValide(
                utilisateur, form.getMotDePasseActuel())) {
            bindingResult.rejectValue("motDePasseActuel", "current",
                    "Le mot de passe actuel est requis pour changer l’adresse e-mail.");
        }
        if (!bindingResult.hasFieldErrors("email")
                && !utilisateurService.emailDisponible(form.getEmail(), utilisateur.getMembre().getId())) {
            bindingResult.rejectValue("email", "duplicate", "Cette adresse e-mail est déjà utilisée.");
        }
        if (bindingResult.hasErrors()) {
            populateMemberPage(utilisateur, model, 0, 0, 0);
            return "mon-espace";
        }

        Utilisateur updated = utilisateurService.modifierProfil(utilisateur, form);
        updateAuthentication(updated, request, response);
        return "redirect:/mon-espace";
    }

    @GetMapping("/mon-espace/mot-de-passe")
    public String afficherChangementMotDePasse(Model model, Authentication authentication) {
        Utilisateur utilisateur = utilisateurService.findByEmail(authentication.getName());
        model.addAttribute("obligatoire", utilisateur.isChangementMotDePasseObligatoire());
        if (!model.containsAttribute("changementMotDePasseForm")) {
            model.addAttribute("changementMotDePasseForm", new ChangerMotDePasseForm());
        }
        return "mon-espace-mot-de-passe";
    }

    @PostMapping("/mon-espace/mot-de-passe")
    public String changerMotDePasse(
            Authentication authentication,
            @Valid @ModelAttribute("changementMotDePasseForm") ChangerMotDePasseForm form,
            BindingResult bindingResult,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response) {
        Utilisateur utilisateur = utilisateurService.findByEmail(authentication.getName());
        if ("1234".equals(form.getNouveauMotDePasse())) {
            bindingResult.rejectValue("nouveauMotDePasse", "temporary",
                    "Le nouveau mot de passe doit être différent du mot de passe initial 1234.");
        }
        if (!bindingResult.hasFieldErrors("nouveauMotDePasse")
                && !bindingResult.hasFieldErrors("confirmation")
                && !form.getNouveauMotDePasse().equals(form.getConfirmation())) {
            bindingResult.rejectValue("confirmation", "mismatch",
                    "Les nouveaux mots de passe ne correspondent pas.");
        }
        if (!utilisateurService.motDePasseActuelValide(utilisateur, form.getMotDePasseActuel())) {
            bindingResult.rejectValue("motDePasseActuel", "current", "Le mot de passe actuel est incorrect.");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("obligatoire", utilisateur.isChangementMotDePasseObligatoire());
            return "mon-espace-mot-de-passe";
        }

        Utilisateur updated = utilisateurService.changerMotDePasse(
                utilisateur, form.getNouveauMotDePasse());
        updateAuthentication(updated, request, response);
        return "redirect:/mon-espace";
    }

    @PostMapping("/membres/{id}/reinitialiser-mot-de-passe")
    public String reinitialiserMotDePasse(@PathVariable long id, RedirectAttributes redirectAttributes) {
        utilisateurService.reinitialiserMotDePasse(id);
        redirectAttributes.addFlashAttribute("success", "Le mot de passe a été réinitialisé à 1234.");
        return "redirect:/membres";
    }

    private void populateMemberPage(
            Utilisateur utilisateur, Model model, int cotisationsPageNumber,
            int contributionsPageNumber, int evenementsPageNumber) {
        cotisationsPageNumber = Math.max(0, cotisationsPageNumber);
        contributionsPageNumber = Math.max(0, contributionsPageNumber);
        evenementsPageNumber = Math.max(0, evenementsPageNumber);
        model.addAttribute("cotisationsPageNumber", cotisationsPageNumber);
        model.addAttribute("contributionsPageNumber", contributionsPageNumber);
        model.addAttribute("evenementsPageNumber", evenementsPageNumber);
        Membre membre = utilisateur.getMembre();
        if (!model.containsAttribute("profilForm")) {
            ProfilMembreForm profil = new ProfilMembreForm();
            profil.setNom(membre.getNom());
            profil.setPrenom(membre.getPrenom());
            profil.setContact(membre.getContact());
            profil.setEmail(membre.getEmail());
            model.addAttribute("profilForm", profil);
        }
        var cotisationsPage = cotisationRepository.findByMembre_IdOrderByDatePaiementDescIdDesc(
                membre.getId(), PaginationSupport.request(cotisationsPageNumber));
        model.addAttribute("cotisationsPage", cotisationsPage);
        model.addAttribute("cotisations", cotisationsPage.getContent());
        model.addAttribute("totalCotisations", cotisationRepository.sumByMembreId(membre.getId()));
        var mesContributionsPage = assistanceService.contributionsByMember(
                membre.getId(), PaginationSupport.request(contributionsPageNumber));
        model.addAttribute("mesContributionsPage", mesContributionsPage);
        model.addAttribute("mesContributions", mesContributionsPage.getContent());
        var evenementsBeneficiairePage = assistanceService.evenementsBeneficiaire(
                membre.getId(), PaginationSupport.request(evenementsPageNumber));
        model.addAttribute("evenementsBeneficiairePage", evenementsBeneficiairePage);
        model.addAttribute("evenementsBeneficiaire", evenementsBeneficiairePage.getContent());
    }

    private void updateAuthentication(
            Utilisateur utilisateur, HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                utilisateur, null, utilisateur.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
