package kz.libratrack.dto;

import kz.libratrack.entity.Book;

public record BookDto(Long id, String title, String author, String isbn, String genre, String description,
                      int availableCopies, int totalCopies, String shelfLocation, String coverUrl) {

    public static BookDto from(Book book) {
        return new BookDto(book.getId(), book.getTitle(), book.getAuthor(), book.getIsbn(),
                book.getGenre() == null ? null : book.getGenre().getName(), book.getDescription(),
                book.getAvailableCopies(), book.getTotalCopies(), book.getShelfLocation(), book.getCoverUrl());
    }
}
