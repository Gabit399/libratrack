package kz.libratrack.controller;

import kz.libratrack.service.LoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @GetMapping
    public String myLoans(Model model, Principal principal) {
        model.addAttribute("loans", loanService.getUserLoans(principal.getName()));
        return "loans";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        loanService.cancel(principal.getName(), id);
        redirect.addFlashAttribute("success", "Reservation cancelled");
        return "redirect:/loans";
    }

    @PostMapping("/{id}/extend")
    public String extend(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        loanService.extend(principal.getName(), id);
        redirect.addFlashAttribute("success", "Loan extended by " + LoanService.EXTENSION_DAYS + " days");
        return "redirect:/loans";
    }
}
