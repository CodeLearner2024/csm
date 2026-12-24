package com.clubsport;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Arrays;

@Controller
public class AssistanceController {

    private final AssistanceService assistanceService;
    private final MembreService membreService;

    public AssistanceController(AssistanceService assistanceService, MembreService membreService) {
        this.assistanceService = assistanceService;
        this.membreService = membreService;
    }

    @GetMapping("/assistance")
    public String contributions(Model model) {
        populateContributionPage(new AssistanceContributionForm(), model, false);
        return "assistance";
    }

    @PostMapping("/assistance")
    public String createContribution(
            @Valid @ModelAttribute("contributionForm") AssistanceContributionForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {
        if (form.getContributeurId() != null
                && !membreService.exists(form.getContributeurId())
                && !bindingResult.hasFieldErrors("contributeurId")) {
            bindingResult.rejectValue("contributeurId", "missing", "Le contributeur sélectionné n’existe pas.");
        }

        if (!bindingResult.hasErrors()) {
            try {
                assistanceService.creerContribution(
                        form, ContexteJournal.depuis(request, authentication.getName()));
            } catch (EvenementClotureException exception) {
                bindingResult.rejectValue("evenementId", "closed", exception.getMessage());
            } catch (BeneficiaireContributeurException exception) {
                bindingResult.rejectValue("contributeurId", "beneficiary", exception.getMessage());
            } catch (AssistanceContributionDejaEnregistreeException exception) {
                bindingResult.rejectValue("contributeurId", "duplicate", exception.getMessage());
            }
        }

        if (bindingResult.hasErrors()) {
            populateContributionPage(form, model, true);
            return "assistance";
        }

        redirectAttributes.addFlashAttribute("success", "La contribution d’assistance a été enregistrée.");
        return "redirect:/assistance";
    }

    @GetMapping("/assistance/evenements")
    public String events(Model model) {
        if (!model.containsAttribute("evenementForm")) {
            model.addAttribute("evenementForm", new EvenementForm());
        }
        populateEventPage(model);
        return "assistance-evenements";
    }

    @PostMapping("/assistance/evenements")
    public String createEvent(
            @Valid @ModelAttribute("evenementForm") EvenementForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (form.getBeneficiaireId() != null
                && !membreService.exists(form.getBeneficiaireId())
                && !bindingResult.hasFieldErrors("beneficiaireId")) {
            bindingResult.rejectValue(
                    "beneficiaireId", "missing", "Le membre bénéficiaire sélectionné n’existe pas.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("openDialog", true);
            populateEventPage(model);
            return "assistance-evenements";
        }

        assistanceService.createEvenement(form);
        redirectAttributes.addFlashAttribute("success", "L’événement a été créé.");
        return "redirect:/assistance/evenements";
    }

    @PostMapping("/assistance/evenements/{id}/cloturer")
    public String closeEvent(@PathVariable long id, RedirectAttributes redirectAttributes) {
        assistanceService.cloturerEvenement(id);
        redirectAttributes.addFlashAttribute("success", "L’événement a été clôturé.");
        return "redirect:/assistance/evenements";
    }

    @PostMapping("/assistance/evenements/{evenementId}/contributions/{contributionId}/supprimer")
    public String deleteContribution(
            @PathVariable long evenementId,
            @PathVariable long contributionId,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {
        assistanceService.supprimerContribution(
                evenementId, contributionId, ContexteJournal.depuis(request, authentication.getName()));
        redirectAttributes.addFlashAttribute("success", "La contribution d’assistance a été supprimée.");
        return "redirect:/assistance/evenements/" + evenementId + "/contributions";
    }

    @GetMapping("/assistance/clotures")
    public String closedEvents(Model model) {
        model.addAttribute("evenements", assistanceService.findEvenements(EvenementStatut.CLOTURE));
        return "assistance-clotures";
    }

    @GetMapping("/assistance/clotures/{id}")
    public String closedEventDetails(@PathVariable long id, Model model) {
        Evenement evenement = assistanceService.findEvenement(id);
        if (evenement.getStatut() != EvenementStatut.CLOTURE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        populateEventDetails(evenement, model, "/assistance/clotures");
        return "assistance-details";
    }

    @GetMapping("/assistance/evenements/{id}/contributions")
    public String eventContributionDetails(@PathVariable long id, Model model) {
        Evenement evenement = assistanceService.findEvenement(id);
        String returnUrl = evenement.getStatut() == EvenementStatut.OUVERT
                ? "/assistance/evenements"
                : "/assistance/clotures";
        populateEventDetails(evenement, model, returnUrl);
        return "assistance-details";
    }

    private void populateEventDetails(Evenement evenement, Model model, String returnUrl) {
        long id = evenement.getId();
        model.addAttribute("evenement", evenement);
        model.addAttribute("contributions", assistanceService.findContributions(id));
        model.addAttribute("totalCollecte", assistanceService.totalCollecte(id));
        model.addAttribute("returnUrl", returnUrl);
    }

    private void populateContributionPage(
            AssistanceContributionForm form, Model model, boolean openDialog) {
        model.addAttribute("contributionForm", form);
        model.addAttribute("evenements", assistanceService.findEvenements(EvenementStatut.OUVERT));
        model.addAttribute("membres", membreService.findAll());
        model.addAttribute("maxDate", LocalDate.now());
        model.addAttribute("openDialog", openDialog);
    }

    private void populateEventPage(Model model) {
        model.addAttribute("evenements", assistanceService.findEvenements(EvenementStatut.OUVERT));
        model.addAttribute("typesEvenement", Arrays.asList(TypeEvenement.values()));
        model.addAttribute("membres", membreService.findAll());
    }
}
