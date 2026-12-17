package kz.libratrack.dto;

import kz.libratrack.entity.Loan;
import kz.libratrack.entity.LoanStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LoanDto(Long id, Long bookId, String bookTitle, String reader, LoanStatus status,
                      LocalDateTime reservedAt, LocalDate pickUpBy, LocalDate dueDate,
                      LocalDateTime returnedAt, boolean extended) {

    public static LoanDto from(Loan loan) {
        return new LoanDto(loan.getId(), loan.getBook().getId(), loan.getBook().getTitle(),
                loan.getUser().getFullName(), loan.getStatus(), loan.getReservedAt(), loan.getPickUpBy(),
                loan.getDueDate(), loan.getReturnedAt(), loan.isExtended());
    }
}
