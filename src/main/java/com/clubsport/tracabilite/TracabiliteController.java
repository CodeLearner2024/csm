package com.clubsport.tracabilite;

import com.clubsport.PaginationSupport;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Controller
public class TracabiliteController {

    private static final ZoneId BUJUMBURA = ZoneId.of("Africa/Bujumbura");

    private final JournalActionService journalActionService;

    public TracabiliteController(JournalActionService journalActionService) {
        this.journalActionService = journalActionService;
    }

    @GetMapping("/tracabilite")
    public String journal(
            @RequestParam(required = false) LocalDate dateDebut,
            @RequestParam(required = false) LocalDate dateFin,
            @RequestParam(required = false) EntiteJournal entite,
            @RequestParam(required = false) ActionJournal action,
            @RequestParam(required = false) String utilisateur,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        Instant debut = dateDebut == null
                ? null : dateDebut.atStartOfDay(BUJUMBURA).toInstant();
        Instant finExclusive = dateFin == null
                ? null : dateFin.plusDays(1).atStartOfDay(BUJUMBURA).toInstant();
        Page<JournalAction> resultPage = journalActionService.rechercher(
                debut,
                finExclusive,
                entite,
                action,
                utilisateur,
                PageRequest.of(Math.max(0, page), PaginationSupport.PAGE_SIZE, Sort.by(
                        Sort.Order.desc("dateOperation"), Sort.Order.desc("id"))));

        model.addAttribute("resultPage", resultPage);
        model.addAttribute("dateDebut", dateDebut);
        model.addAttribute("dateFin", dateFin);
        model.addAttribute("entite", entite);
        model.addAttribute("action", action);
        model.addAttribute("utilisateur", utilisateur);
        model.addAttribute("entites", EntiteJournal.values());
        model.addAttribute("actions", ActionJournal.values());
        model.addAttribute("zoneBujumbura", BUJUMBURA);
        return "tracabilite";
    }
}
