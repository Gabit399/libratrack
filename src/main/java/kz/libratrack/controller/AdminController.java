package kz.libratrack.controller;

import jakarta.validation.Valid;
import kz.libratrack.dto.BookForm;
import kz.libratrack.exception.BusinessException;
import kz.libratrack.service.BookService;
import kz.libratrack.service.LoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final BookService bookService;
    private final LoanService loanService;

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("stats", loanService.getStats());
        model.addAttribute("reservations", loanService.getPendingReservations());
        model.addAttribute("loans", loanService.getIssuedLoans());
        return "admin/dashboard";
    }

    @PostMapping("/loans/{id}/issue")
    public String issue(@PathVariable Long id, RedirectAttributes redirect) {
        loanService.issue(id);
        redirect.addFlashAttribute("success", "Book issued for " + LoanService.LOAN_DAYS + " days");
        return "redirect:/admin";
    }

    @PostMapping("/loans/{id}/return")
    public String returnBook(@PathVariable Long id, RedirectAttributes redirect) {
        loanService.returnBook(id);
        redirect.addFlashAttribute("success", "Book returned");
        return "redirect:/admin";
    }

    @GetMapping("/books")
    public String books(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("books", bookService.search(q, null, false));
        model.addAttribute("q", q);
        return "admin/books";
    }

    @GetMapping("/books/new")
    public String newBook(Model model) {
        return bookForm(model, new BookForm(), null);
    }

    @PostMapping("/books")
    public String create(@Valid @ModelAttribute("form") BookForm form, BindingResult result, Model model,
                         RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                bookService.create(form);
                redirect.addFlashAttribute("success", "Book added to the catalog");
                return "redirect:/admin/books";
            } catch (BusinessException e) {
                result.reject("business", e.getMessage());
            }
        }
        return bookForm(model, form, null);
    }

    @GetMapping("/books/{id}/edit")
    public String editBook(@PathVariable Long id, Model model) {
        return bookForm(model, BookForm.from(bookService.getById(id)), id);
    }

    @PostMapping("/books/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") BookForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                bookService.update(id, form);
                redirect.addFlashAttribute("success", "Book updated");
                return "redirect:/admin/books";
            } catch (BusinessException e) {
                result.reject("business", e.getMessage());
            }
        }
        return bookForm(model, form, id);
    }

    @PostMapping("/books/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            bookService.delete(id);
            redirect.addFlashAttribute("success", "Book deleted");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/books";
    }

    private String bookForm(Model model, BookForm form, Long bookId) {
        model.addAttribute("form", form);
        model.addAttribute("bookId", bookId);
        model.addAttribute("genres", bookService.getGenres());
        return "admin/book-form";
    }
}
