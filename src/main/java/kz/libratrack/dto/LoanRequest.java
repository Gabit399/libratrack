package kz.libratrack.dto;

import jakarta.validation.constraints.NotNull;

public record LoanRequest(@NotNull(message = "Book is required") Long bookId) {
}
