package kz.libratrack.dto;

public record LibraryStats(long books, long activeLoans, long overdueLoans, long readers) {
}
