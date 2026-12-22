package com.clubsport;

import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Controller
public class HomeController {

    private final MembreService membreService;
    private final ParametreCotisationService parametreCotisationService;
    private final CotisationService cotisationService;
    private final RapportService rapportService;
    private final RapportPdfService rapportPdfService;

    public HomeController(
            MembreService membreService,
            ParametreCotisationService parametreCotisationService,
            CotisationService cotisationService,
            RapportService rapportService,
            RapportPdfService rapportPdfService) {
        this.membreService = membreService;
        this.parametreCotisationService = parametreCotisationService;
        this.cotisationService = cotisationService;
        this.rapportService = rapportService;
        this.rapportPdfService = rapportPdfService;
    }

    @InitBinder
    void trimStringFields(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("stats", new DashboardStats(
                membreService.count(),
                cotisationService.totalMontants(),
                BigDecimal.ZERO));
        return "home";
    }

    @GetMapping("/menu")
    public String menu() {
        return "menu";
    }

    @GetMapping("/rapports")
    public String reports() {
        return "rapports";
    }

    @GetMapping("/rapports/date")
    public String dateReport(
            @Valid @ModelAttribute("rapportDateForm") RapportDateForm form,
            BindingResult bindingResult,
            Model model) {
        if (form.getDate() == null) {
            form.setDate(LocalDate.now());
        }
        if (!bindingResult.hasErrors()) {
            model.addAttribute("rapport", rapportService.rapportJournalier(form.getDate()));
        }
        return "rapport-date";
    }

    @GetMapping("/rapports/mensuel")
    public String monthlyReport(
            @Valid @ModelAttribute("rapportForm") RapportMensuelForm form,
            BindingResult bindingResult,
            Model model) {
        Map<Integer, String> moisOptions = new LinkedHashMap<>();
        for (Month month : Month.values()) {
            String name = month.getDisplayName(TextStyle.FULL, Locale.FRENCH);
            moisOptions.put(month.getValue(), name.substring(0, 1).toUpperCase(Locale.FRENCH) + name.substring(1));
        }
        model.addAttribute("moisOptions", moisOptions);
        if (!bindingResult.hasErrors()) {
            model.addAttribute("rapport", rapportService.rapportMensuel(
                    YearMonth.of(form.getAnnee(), form.getMois())));
        }
        return "rapport-mensuel";
    }

    @GetMapping("/rapports/mensuel/pdf")
    public ResponseEntity<byte[]> exportMonthlyReport(
            @Valid @ModelAttribute("rapportForm") RapportMensuelForm form,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().build();
        }

        YearMonth periode = YearMonth.of(form.getAnnee(), form.getMois());
        String libelleMois = Month.of(form.getMois())
                .getDisplayName(TextStyle.FULL, Locale.FRENCH);
        libelleMois = libelleMois.substring(0, 1).toUpperCase(Locale.FRENCH) + libelleMois.substring(1);
        byte[] pdf = rapportPdfService.generer(
                "Rapport mensuel",
                libelleMois + " " + form.getAnnee(),
                rapportService.rapportMensuel(periode));
        return pdfResponse(pdf, "Rapport-mensuel-" + slugify(libelleMois)
                + "-" + form.getAnnee() + ".pdf");
    }

    @GetMapping("/rapports/date/pdf")
    public ResponseEntity<byte[]> exportDateReport(
            @Valid @ModelAttribute("rapportDateForm") RapportDateForm form,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().build();
        }

        byte[] pdf = rapportPdfService.generer(
                "Rapport par date",
                form.getDate().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                rapportService.rapportJournalier(form.getDate()));
        return pdfResponse(pdf, "rapport-date-" + form.getDate() + ".pdf");
    }

    private ResponseEntity<byte[]> pdfResponse(byte[] pdf, String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(pdf);
    }

    private String slugify(String value) {
        return java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    @GetMapping("/membres")
    public String members(@ModelAttribute("membreForm") MembreForm membreForm, Model model) {
        model.addAttribute("membres", membreService.findAll());
        model.addAttribute("openDialog", false);
        return "membres";
    }

    @GetMapping("/membres/{id}/modifier")
    public String editMember(@PathVariable long id, Model model) {
        Membre membre = membreService.findById(id);
        MembreForm form = new MembreForm();
        form.setId(membre.getId());
        form.setNom(membre.getNom());
        form.setPrenom(membre.getPrenom());
        form.setContact(membre.getContact());
        form.setEmail(membre.getEmail());
        model.addAttribute("membreForm", form);
        model.addAttribute("membres", membreService.findAll());
        model.addAttribute("openDialog", true);
        model.addAttribute("editing", true);
        return "membres";
    }

    @PostMapping("/membres")
    public String createMember(
            @Valid @ModelAttribute("membreForm") MembreForm membreForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasFieldErrors("email")
                && membreService.emailExistsForAnotherMember(membreForm.getEmail(), null)) {
            bindingResult.rejectValue("email", "duplicate", "Cette adresse e-mail est déjà utilisée.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("membres", membreService.findAll());
            model.addAttribute("openDialog", true);
            return "membres";
        }

        membreService.create(membreForm);
        redirectAttributes.addFlashAttribute("success", "Le membre a été ajouté avec succès.");
        return "redirect:/membres";
    }

    @PostMapping("/membres/{id}")
    public String updateMember(
            @PathVariable long id,
            @Valid @ModelAttribute("membreForm") MembreForm membreForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        membreService.findById(id);
        membreForm.setId(id);
        if (!bindingResult.hasFieldErrors("email")
                && membreService.emailExistsForAnotherMember(membreForm.getEmail(), id)) {
            bindingResult.rejectValue("email", "duplicate", "Cette adresse e-mail est déjà utilisée.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("membres", membreService.findAll());
            model.addAttribute("openDialog", true);
            model.addAttribute("editing", true);
            return "membres";
        }

        membreService.update(id, membreForm);
        redirectAttributes.addFlashAttribute("success", "Le membre a été modifié avec succès.");
        return "redirect:/membres";
    }

    @PostMapping("/membres/{id}/supprimer")
    public String deleteMember(@PathVariable long id, RedirectAttributes redirectAttributes) {
        if (membreService.delete(id)) {
            redirectAttributes.addFlashAttribute("success", "Le membre a été supprimé avec succès.");
        } else {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Ce membre ne peut pas être supprimé, car des cotisations lui sont associées.");
        }
        return "redirect:/membres";
    }

    @GetMapping("/cotisations")
    public String contributions(@ModelAttribute("cotisationForm") CotisationForm form, Model model) {
        if (form.getDatePaiement() == null) {
            form.setDatePaiement(LocalDate.now());
        }
        model.addAttribute("cotisations", cotisationService.findAll());
        model.addAttribute("membres", membreService.findAll());
        model.addAttribute("openDialog", false);
        model.addAttribute("maxDate", LocalDate.now());
        return "cotisations";
    }

    @PostMapping("/cotisations")
    public String createContribution(
            @Valid @ModelAttribute("cotisationForm") CotisationForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasFieldErrors("membreId") && !cotisationService.membreExists(form.getMembreId())) {
            bindingResult.rejectValue("membreId", "missing", "Le membre sélectionné n’existe pas.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("cotisations", cotisationService.findAll());
            model.addAttribute("membres", membreService.findAll());
            model.addAttribute("openDialog", true);
            model.addAttribute("maxDate", LocalDate.now());
            return "cotisations";
        }

        cotisationService.create(form);
        redirectAttributes.addFlashAttribute("success", "La cotisation a été enregistrée avec succès.");
        return "redirect:/cotisations";
    }

    @GetMapping("/parametres")
    public String settings(@ModelAttribute("parametresForm") ParametresForm form, Model model) {
        var savedSettings = parametreCotisationService.findCurrent();
        savedSettings.ifPresent(parameter -> {
            form.setDateDebutCycle(parameter.getDateDebutCycle());
            form.setMontant(parameter.getMontant());
        });
        model.addAttribute("hasSavedSettings", savedSettings.isPresent());
        return "parametres";
    }

    @PostMapping("/parametres")
    public String saveSettings(
            @Valid @ModelAttribute("parametresForm") ParametresForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("hasSavedSettings", parametreCotisationService.findCurrent().isPresent());
            return "parametres";
        }

        parametreCotisationService.save(form);
        redirectAttributes.addFlashAttribute("success", "Les paramètres ont été enregistrés avec succès.");
        return "redirect:/parametres";
    }
}
