package com.clubsport;

import com.clubsport.assistance.AssistanceService;
import com.clubsport.cotisations.Cotisation;
import com.clubsport.cotisations.CotisationDejaEnregistreeException;
import com.clubsport.cotisations.CotisationForm;
import com.clubsport.cotisations.CotisationService;
import com.clubsport.membres.Membre;
import com.clubsport.membres.MembreForm;
import com.clubsport.membres.MembreService;
import com.clubsport.parametres.ParametresForm;
import com.clubsport.parametres.ParametreCotisationService;
import com.clubsport.rapports.RapportDateForm;
import com.clubsport.rapports.RapportExcelService;
import com.clubsport.rapports.RapportMensuelForm;
import com.clubsport.rapports.RapportJournalier;
import com.clubsport.rapports.RapportMensuel;
import com.clubsport.rapports.RapportPdfService;
import com.clubsport.rapports.RapportService;
import com.clubsport.tracabilite.ContexteJournal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
    private final RapportExcelService rapportExcelService;
    private final AssistanceService assistanceService;

    public HomeController(
            MembreService membreService,
            ParametreCotisationService parametreCotisationService,
            CotisationService cotisationService,
            RapportService rapportService,
            RapportPdfService rapportPdfService,
            RapportExcelService rapportExcelService,
            AssistanceService assistanceService) {
        this.membreService = membreService;
        this.parametreCotisationService = parametreCotisationService;
        this.cotisationService = cotisationService;
        this.rapportService = rapportService;
        this.rapportPdfService = rapportPdfService;
        this.rapportExcelService = rapportExcelService;
        this.assistanceService = assistanceService;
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
                BigDecimal.ZERO,
                assistanceService.totalCollecteEvenementsOuverts(),
                assistanceService.nombreEvenementsOuverts()));
        model.addAttribute("monthlyChart", cotisationService.monthlyTotals(YearMonth.now()));
        return "home";
    }

    @GetMapping("/menu")
    public String menu() {
        return "redirect:/";
    }

    @GetMapping("/rapports")
    public String reports() {
        return "rapports";
    }

    @GetMapping("/rapports/date")
    public String dateReport(
            @Valid @ModelAttribute("rapportDateForm") RapportDateForm form,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        if (form.getDate() == null) {
            form.setDate(LocalDate.now());
        }
        if (!bindingResult.hasErrors()) {
            RapportJournalier rapport = rapportService.rapportJournalier(form.getDate());
            model.addAttribute("rapport", rapport);
            model.addAttribute("rapportPage", PaginationSupport.fromList(rapport.lignes(), page));
        }
        return "rapport-date";
    }

    @GetMapping("/rapports/mensuel")
    public String monthlyReport(
            @Valid @ModelAttribute("rapportForm") RapportMensuelForm form,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        Map<Integer, String> moisOptions = new LinkedHashMap<>();
        for (Month month : Month.values()) {
            String name = month.getDisplayName(TextStyle.FULL, Locale.FRENCH);
            moisOptions.put(month.getValue(), name.substring(0, 1).toUpperCase(Locale.FRENCH) + name.substring(1));
        }
        model.addAttribute("moisOptions", moisOptions);
        if (!bindingResult.hasErrors()) {
            RapportMensuel rapport = rapportService.rapportMensuel(
                    YearMonth.of(form.getAnnee(), form.getMois()));
            model.addAttribute("rapport", rapport);
            model.addAttribute("rapportPage", PaginationSupport.fromList(rapport.lignes(), page));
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

    @GetMapping("/rapports/mensuel/excel")
    public ResponseEntity<byte[]> exportMonthlyReportExcel(
            @Valid @ModelAttribute("rapportForm") RapportMensuelForm form,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().build();
        }
        byte[] excel = rapportExcelService.generer(
                rapportService.rapportMensuel(YearMonth.of(form.getAnnee(), form.getMois())));
        return excelResponse(excel,
                "Rapport-mensuel-" + form.getAnnee() + "-" + form.getMois() + ".xlsx");
    }

    @GetMapping("/rapports/date/excel")
    public ResponseEntity<byte[]> exportDateReportExcel(
            @Valid @ModelAttribute("rapportDateForm") RapportDateForm form,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().build();
        }
        byte[] excel = rapportExcelService.generer(rapportService.rapportJournalier(form.getDate()));
        return excelResponse(excel, "rapport-journalier-" + form.getDate() + ".xlsx");
    }

    private ResponseEntity<byte[]> excelResponse(byte[] excel, String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(excel);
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
    public String members(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @ModelAttribute("membreForm") MembreForm membreForm,
            Model model) {
        populateMembersPage(q, page, model);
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
        populateMembersPage("", 0, model);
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
            populateMembersPage("", 0, model);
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
            populateMembersPage("", 0, model);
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
    public String contributions(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @ModelAttribute("cotisationForm") CotisationForm form,
            Model model) {
        if (form.getDatePaiement() == null) {
            form.setDatePaiement(LocalDate.now());
        }
        populateContributionPage(form, model, q, date, false, page);
        return "cotisations";
    }

    @GetMapping("/cotisations/{id}/modifier")
    public String editContribution(@PathVariable long id, Model model) {
        Cotisation cotisation = cotisationService.findById(id);
        CotisationForm form = new CotisationForm();
        form.setId(cotisation.getId());
        form.setDatePaiement(cotisation.getDatePaiement());
        form.setMembreId(cotisation.getMembre().getId());
        form.setMontant(cotisation.getMontant());
        model.addAttribute("editing", true);
        populateContributionPage(form, model, "", null, true, 0);
        return "cotisations";
    }

    @PostMapping("/cotisations")
    public String createContribution(
            @Valid @ModelAttribute("cotisationForm") CotisationForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {
        if (!bindingResult.hasFieldErrors("membreId") && !cotisationService.membreExists(form.getMembreId())) {
            bindingResult.rejectValue("membreId", "missing", "Le membre sélectionné n’existe pas.");
        }

        if (bindingResult.hasErrors()) {
            populateContributionPage(form, model, "", null, true, 0);
            return "cotisations";
        }

        try {
            cotisationService.create(form, ContexteJournal.depuis(request, authentication.getName()));
        } catch (CotisationDejaEnregistreeException exception) {
            bindingResult.rejectValue("membreId", "duplicate", exception.getMessage());
            populateContributionPage(form, model, "", null, true, 0);
            return "cotisations";
        }
        redirectAttributes.addFlashAttribute("success", "La cotisation a été enregistrée avec succès.");
        return "redirect:/cotisations";
    }

    @PostMapping("/cotisations/{id}")
    public String updateContribution(
            @PathVariable long id,
            @Valid @ModelAttribute("cotisationForm") CotisationForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {
        cotisationService.findById(id);
        form.setId(id);
        if (!bindingResult.hasFieldErrors("membreId") && !cotisationService.membreExists(form.getMembreId())) {
            bindingResult.rejectValue("membreId", "missing", "Le membre sélectionné n’existe pas.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", true);
            populateContributionPage(form, model, "", null, true, 0);
            return "cotisations";
        }

        try {
            cotisationService.update(id, form, ContexteJournal.depuis(request, authentication.getName()));
        } catch (CotisationDejaEnregistreeException exception) {
            bindingResult.rejectValue("membreId", "duplicate", exception.getMessage());
            model.addAttribute("editing", true);
            populateContributionPage(form, model, "", null, true, 0);
            return "cotisations";
        }
        redirectAttributes.addFlashAttribute("success", "La cotisation a été modifiée avec succès.");
        return "redirect:/cotisations";
    }

    @PostMapping("/cotisations/{id}/supprimer")
    public String deleteContribution(
            @PathVariable long id,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {
        cotisationService.delete(id, ContexteJournal.depuis(request, authentication.getName()));
        redirectAttributes.addFlashAttribute("success", "La cotisation a été supprimée avec succès.");
        return "redirect:/cotisations";
    }

    private void populateContributionPage(
            CotisationForm form, Model model, String query, LocalDate date, boolean openDialog, int page) {
        model.addAttribute("cotisationForm", form);
        model.addAttribute("q", query);
        model.addAttribute("dateFilter", date);
        var cotisationsPage = cotisationService.search(query, date, PaginationSupport.request(page));
        model.addAttribute("cotisationsPage", cotisationsPage);
        model.addAttribute("cotisations", cotisationsPage.getContent());
        model.addAttribute("membres", membreService.findAll());
        model.addAttribute("openDialog", openDialog);
        model.addAttribute("editing", form.getId() != null);
        model.addAttribute("maxDate", LocalDate.now());
    }

    private void populateMembersPage(String query, int page, Model model) {
        var membresPage = membreService.searchByName(
                query, PaginationSupport.request(page, org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Order.asc("nom"),
                        org.springframework.data.domain.Sort.Order.asc("prenom"))));
        model.addAttribute("membresPage", membresPage);
        model.addAttribute("membres", membresPage.getContent());
        model.addAttribute("q", query);
    }

    @GetMapping("/parametres")
    public String settings(@ModelAttribute("parametresForm") ParametresForm form, Model model) {
        var savedSettings = parametreCotisationService.findCurrent();
        savedSettings.ifPresent(parameter -> {
            form.setNomClub(parameter.getNomClub());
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
