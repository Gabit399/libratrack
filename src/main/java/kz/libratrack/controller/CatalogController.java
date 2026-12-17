package kz.libratrack.controller;

import jakarta.servlet.http.HttpServletRequest;
import kz.libratrack.service.BookService;
import kz.libratrack.service.LoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class CatalogController {

    private final BookService bookService;
    private final LoanService loanService;

    @GetMapping("/books")
    public String catalog(@RequestParam(required = false) String q,
                          @RequestParam(required = false) Long genre,
                          @RequestParam(defaultValue = "false") boolean available,
                          Model model) {
        model.addAttribute("books", bookService.search(q, genre, available));
        model.addAttribute("genres", bookService.getGenres());
        model.addAttribute("q", q);
        model.addAttribute("genre", genre);
        model.addAttribute("available", available);
        return "catalog";
    }

    @GetMapping("/books/{id}")
    public String details(@PathVariable Long id, Model model, Principal principal, HttpServletRequest request) {
        model.addAttribute("book", bookService.getById(id));
        model.addAttribute("alreadyTaken",
                request.isUserInRole("READER") && loanService.hasActiveLoan(principal.getName(), id));
        return "book-details";
    }
}
