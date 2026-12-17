package kz.libratrack.service;

import kz.libratrack.entity.Book;
import kz.libratrack.entity.Loan;
import kz.libratrack.entity.LoanStatus;
import kz.libratrack.entity.User;
import kz.libratrack.exception.BusinessException;
import kz.libratrack.exception.NotFoundException;
import kz.libratrack.repository.BookRepository;
import kz.libratrack.repository.LoanRepository;
import kz.libratrack.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final String EMAIL = "reader@test.kz";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    @Mock
    private LoanRepository loanRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserService userService;

    private LoanService loanService;
    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        loanService = new LoanService(loanRepository, bookRepository, userRepository, userService, clock);
        user = User.builder().id(1L).email(EMAIL).build();
        book = Book.builder().id(10L).title("Clean Code").totalCopies(3).availableCopies(2).build();
    }

    @Test
    void reserveCreatesLoanAndTakesOneCopy() {
        when(userService.getByEmail(EMAIL)).thenReturn(user);
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(loanRepository.save(any(Loan.class))).thenAnswer(call -> call.getArgument(0));

        Loan loan = loanService.reserve(EMAIL, 10L);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RESERVED);
        assertThat(loan.getReservedAt()).isEqualTo(NOW);
        assertThat(loan.getPickUpBy()).isEqualTo(TODAY.plusDays(3));
        assertThat(book.getAvailableCopies()).isEqualTo(1);
    }

    @Test
    void reserveFailsWhenNoCopiesAreAvailable() {
        book.setAvailableCopies(0);
        when(userService.getByEmail(EMAIL)).thenReturn(user);
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> loanService.reserve(EMAIL, 10L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("No copies");
        verify(loanRepository, never()).save(any());
    }

    @Test
    void reserveFailsWhenReaderHasFiveActiveLoans() {
        when(userService.getByEmail(EMAIL)).thenReturn(user);
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(loanRepository.countByUserIdAndStatusIn(1L, LoanStatus.ACTIVE)).thenReturn(5L);

        assertThatThrownBy(() -> loanService.reserve(EMAIL, 10L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("at most 5");
        assertThat(book.getAvailableCopies()).isEqualTo(2);
    }

    @Test
    void reserveFailsWhenReaderAlreadyHasTheBook() {
        when(userService.getByEmail(EMAIL)).thenReturn(user);
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(loanRepository.existsByUserIdAndBookIdAndStatusIn(1L, 10L, LoanStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> loanService.reserve(EMAIL, 10L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("already");
    }

    @Test
    void cancelReleasesTheCopy() {
        Loan loan = ownLoan(LoanStatus.RESERVED);

        loanService.cancel(EMAIL, 100L);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.CANCELLED);
        assertThat(book.getAvailableCopies()).isEqualTo(3);
    }

    @Test
    void readerCannotChangeAnotherReadersLoan() {
        ownLoan(LoanStatus.RESERVED).setUser(User.builder().id(2L).build());

        assertThatThrownBy(() -> loanService.cancel(EMAIL, 100L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void extendAddsSevenDaysOnlyOnce() {
        Loan loan = ownLoan(LoanStatus.BORROWED);
        loan.setDueDate(TODAY);

        loanService.extend(EMAIL, 100L);

        assertThat(loan.getDueDate()).isEqualTo(TODAY.plusDays(7));
        assertThatThrownBy(() -> loanService.extend(EMAIL, 100L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("already been extended");
    }

    @Test
    void extendFailsAfterTheDueDate() {
        ownLoan(LoanStatus.BORROWED).setDueDate(TODAY.minusDays(1));

        assertThatThrownBy(() -> loanService.extend(EMAIL, 100L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void issueSetsDueDateInFourteenDays() {
        Loan loan = loan(LoanStatus.RESERVED);
        when(loanRepository.findById(100L)).thenReturn(Optional.of(loan));

        loanService.issue(100L);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.BORROWED);
        assertThat(loan.getDueDate()).isEqualTo(TODAY.plusDays(14));
    }

    @Test
    void returnBookReleasesTheCopyOnlyOnce() {
        Loan loan = loan(LoanStatus.OVERDUE);
        when(loanRepository.findById(100L)).thenReturn(Optional.of(loan));

        loanService.returnBook(100L);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(book.getAvailableCopies()).isEqualTo(3);
        assertThatThrownBy(() -> loanService.returnBook(100L)).isInstanceOf(BusinessException.class);
        assertThat(book.getAvailableCopies()).isEqualTo(3);
    }

    @Test
    void expiredLoansBecomeOverdueAndOldReservationsAreCancelled() {
        Loan borrowed = loan(LoanStatus.BORROWED);
        Loan reserved = loan(LoanStatus.RESERVED);
        when(loanRepository.findByStatusAndDueDateBefore(LoanStatus.BORROWED, TODAY)).thenReturn(List.of(borrowed));
        when(loanRepository.findByStatusAndReservedAtBefore(LoanStatus.RESERVED, TODAY.minusDays(3).atStartOfDay()))
                .thenReturn(List.of(reserved));

        loanService.updateExpiredLoans();

        assertThat(borrowed.getStatus()).isEqualTo(LoanStatus.OVERDUE);
        assertThat(reserved.getStatus()).isEqualTo(LoanStatus.CANCELLED);
        assertThat(book.getAvailableCopies()).isEqualTo(3);
    }

    private Loan loan(LoanStatus status) {
        return Loan.builder().id(100L).user(user).book(book).status(status).reservedAt(NOW).build();
    }

    private Loan ownLoan(LoanStatus status) {
        Loan loan = loan(status);
        when(loanRepository.findById(100L)).thenReturn(Optional.of(loan));
        when(userService.getByEmail(EMAIL)).thenReturn(user);
        return loan;
    }
}
