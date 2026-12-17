package kz.libratrack.service;

import kz.libratrack.dto.LibraryStats;
import kz.libratrack.entity.Book;
import kz.libratrack.entity.Loan;
import kz.libratrack.entity.LoanStatus;
import kz.libratrack.entity.Role;
import kz.libratrack.entity.User;
import kz.libratrack.exception.BusinessException;
import kz.libratrack.exception.NotFoundException;
import kz.libratrack.repository.BookRepository;
import kz.libratrack.repository.LoanRepository;
import kz.libratrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoanService {

    public static final int MAX_ACTIVE_LOANS = 5;
    public static final int LOAN_DAYS = 14;
    public static final int EXTENSION_DAYS = 7;

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final Clock clock;

    public List<Loan> getUserLoans(String email) {
        return loanRepository.findByUserIdOrderByReservedAtDesc(userService.getByEmail(email).getId());
    }

    public List<Loan> getPendingReservations() {
        return loanRepository.findByStatusOrderByReservedAt(LoanStatus.RESERVED);
    }

    public List<Loan> getIssuedLoans() {
        return loanRepository.findByStatusInOrderByDueDate(LoanStatus.ISSUED);
    }

    public boolean hasActiveLoan(String email, Long bookId) {
        return loanRepository.existsByUserIdAndBookIdAndStatusIn(
                userService.getByEmail(email).getId(), bookId, LoanStatus.ACTIVE);
    }

    public LibraryStats getStats() {
        return new LibraryStats(
                bookRepository.count(),
                loanRepository.countByStatusIn(LoanStatus.ISSUED),
                loanRepository.countByStatus(LoanStatus.OVERDUE),
                userRepository.countByRole(Role.READER));
    }

    @Transactional
    public Loan reserve(String email, Long bookId) {
        User user = userService.getByEmail(email);
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException("Book not found"));

        if (loanRepository.existsByUserIdAndBookIdAndStatusIn(user.getId(), bookId, LoanStatus.ACTIVE)) {
            throw new BusinessException("You already have this book reserved or on loan");
        }
        if (loanRepository.countByUserIdAndStatusIn(user.getId(), LoanStatus.ACTIVE) >= MAX_ACTIVE_LOANS) {
            throw new BusinessException("You can have at most " + MAX_ACTIVE_LOANS + " active loans");
        }
        if (book.getAvailableCopies() <= 0) {
            throw new BusinessException("No copies of this book are available");
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        return loanRepository.save(Loan.builder()
                .user(user)
                .book(book)
                .reservedAt(LocalDateTime.now(clock))
                .status(LoanStatus.RESERVED)
                .build());
    }

    @Transactional
    public Loan cancel(String email, Long loanId) {
        Loan loan = getOwnLoan(email, loanId);
        if (loan.getStatus() != LoanStatus.RESERVED) {
            throw new BusinessException("Only a reservation can be cancelled");
        }
        loan.setStatus(LoanStatus.CANCELLED);
        releaseCopy(loan);
        return loan;
    }

    @Transactional
    public Loan extend(String email, Long loanId) {
        Loan loan = getOwnLoan(email, loanId);
        if (loan.getStatus() != LoanStatus.BORROWED || loan.getDueDate().isBefore(LocalDate.now(clock))) {
            throw new BusinessException("Only a borrowed book that is not overdue can be extended");
        }
        if (loan.isExtended()) {
            throw new BusinessException("This loan has already been extended");
        }
        loan.setDueDate(loan.getDueDate().plusDays(EXTENSION_DAYS));
        loan.setExtended(true);
        return loan;
    }

    @Transactional
    public Loan issue(Long loanId) {
        Loan loan = getById(loanId);
        if (loan.getStatus() != LoanStatus.RESERVED) {
            throw new BusinessException("Only a reserved book can be issued");
        }
        loan.setStatus(LoanStatus.BORROWED);
        loan.setIssuedAt(LocalDateTime.now(clock));
        loan.setDueDate(LocalDate.now(clock).plusDays(LOAN_DAYS));
        return loan;
    }

    @Transactional
    public Loan returnBook(Long loanId) {
        Loan loan = getById(loanId);
        if (!LoanStatus.ISSUED.contains(loan.getStatus())) {
            throw new BusinessException("Only a borrowed book can be returned");
        }
        loan.setStatus(LoanStatus.RETURNED);
        loan.setReturnedAt(LocalDateTime.now(clock));
        releaseCopy(loan);
        return loan;
    }

    @Scheduled(fixedRateString = "PT1H")
    @Transactional
    public void updateExpiredLoans() {
        LocalDate today = LocalDate.now(clock);
        loanRepository.findByStatusAndDueDateBefore(LoanStatus.BORROWED, today)
                .forEach(loan -> loan.setStatus(LoanStatus.OVERDUE));
        loanRepository.findByStatusAndReservedAtBefore(
                        LoanStatus.RESERVED, today.minusDays(Loan.PICK_UP_DAYS).atStartOfDay())
                .forEach(loan -> {
                    loan.setStatus(LoanStatus.CANCELLED);
                    releaseCopy(loan);
                });
    }

    private Loan getById(Long id) {
        return loanRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Loan not found"));
    }

    private Loan getOwnLoan(String email, Long loanId) {
        Loan loan = getById(loanId);
        if (!loan.getUser().getId().equals(userService.getByEmail(email).getId())) {
            throw new NotFoundException("Loan not found");
        }
        return loan;
    }

    private static void releaseCopy(Loan loan) {
        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
    }
}
