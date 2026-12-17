package kz.libratrack.controller.api;

import jakarta.validation.Valid;
import kz.libratrack.dto.LoanDto;
import kz.libratrack.dto.LoanRequest;
import kz.libratrack.service.LoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanRestController {

    private final LoanService loanService;

    @GetMapping("/my")
    public List<LoanDto> myLoans(Principal principal) {
        return loanService.getUserLoans(principal.getName()).stream().map(LoanDto::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanDto reserve(@Valid @RequestBody LoanRequest request, Principal principal) {
        return LoanDto.from(loanService.reserve(principal.getName(), request.bookId()));
    }

    @PatchMapping("/{id}/cancel")
    public LoanDto cancel(@PathVariable Long id, Principal principal) {
        return LoanDto.from(loanService.cancel(principal.getName(), id));
    }

    @PatchMapping("/{id}/extend")
    public LoanDto extend(@PathVariable Long id, Principal principal) {
        return LoanDto.from(loanService.extend(principal.getName(), id));
    }

    @PatchMapping("/{id}/issue")
    public LoanDto issue(@PathVariable Long id) {
        return LoanDto.from(loanService.issue(id));
    }

    @PatchMapping("/{id}/return")
    public LoanDto returnBook(@PathVariable Long id) {
        return LoanDto.from(loanService.returnBook(id));
    }
}
