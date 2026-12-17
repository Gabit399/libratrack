package kz.libratrack.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kz.libratrack.entity.Book;
import lombok.Data;

@Data
public class BookForm {

    @NotBlank(message = "Enter the title")
    @Size(max = 200, message = "Title must be at most 200 characters")
    private String title;

    @NotBlank(message = "Enter the author")
    @Size(max = 200, message = "Author must be at most 200 characters")
    private String author;

    @NotBlank(message = "Enter the ISBN")
    @Pattern(regexp = "^$|^(97[89]-?\\d{10}|\\d{9}[\\dXx])$",
            message = "ISBN must look like 978-0132350884 or have 10 digits")
    private String isbn;

    @NotNull(message = "Enter the number of copies")
    @Min(value = 0, message = "Copies cannot be negative")
    @Max(value = 1000, message = "Copies must be at most 1000")
    private Integer totalCopies = 1;

    @NotNull(message = "Choose a genre")
    private Long genreId;

    @Size(max = 100, message = "Shelf location must be at most 100 characters")
    private String shelfLocation;

    @Size(max = 500, message = "Cover URL must be at most 500 characters")
    @Pattern(regexp = "^$|^https?://\\S+$", message = "Cover URL must start with http:// or https://")
    private String coverUrl;

    @Size(max = 2000, message = "Description must be at most 2000 characters")
    private String description;

    public static BookForm from(Book book) {
        BookForm form = new BookForm();
        form.setTitle(book.getTitle());
        form.setAuthor(book.getAuthor());
        form.setIsbn(book.getIsbn());
        form.setTotalCopies(book.getTotalCopies());
        form.setGenreId(book.getGenre() == null ? null : book.getGenre().getId());
        form.setShelfLocation(book.getShelfLocation());
        form.setCoverUrl(book.getCoverUrl());
        form.setDescription(book.getDescription());
        return form;
    }
}
