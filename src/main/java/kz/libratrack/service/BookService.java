package kz.libratrack.service;

import jakarta.persistence.criteria.Predicate;
import kz.libratrack.dto.BookForm;
import kz.libratrack.entity.Book;
import kz.libratrack.entity.Genre;
import kz.libratrack.exception.BusinessException;
import kz.libratrack.exception.NotFoundException;
import kz.libratrack.repository.BookRepository;
import kz.libratrack.repository.GenreRepository;
import kz.libratrack.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;
    private final LoanRepository loanRepository;

    public List<Book> search(String query, Long genreId, boolean availableOnly) {
        return bookRepository.findAll(matches(query, genreId, availableOnly), Sort.by("title"));
    }

    public Book getById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found"));
    }

    public List<Genre> getGenres() {
        return genreRepository.findAllByOrderByName();
    }

    @Transactional
    public Book create(BookForm form) {
        Book book = new Book();
        apply(form, book);
        return bookRepository.save(book);
    }

    @Transactional
    public Book update(Long id, BookForm form) {
        Book book = getById(id);
        apply(form, book);
        return book;
    }

    @Transactional
    public void delete(Long id) {
        Book book = getById(id);
        if (loanRepository.existsByBookId(id)) {
            throw new BusinessException("This book has loan history and cannot be deleted. "
                    + "Set its copies to 0 to withdraw it.");
        }
        bookRepository.delete(book);
    }

    private void apply(BookForm form, Book book) {
        String isbn = form.getIsbn().replace("-", "").toUpperCase(Locale.ROOT);
        bookRepository.findByIsbn(isbn)
                .filter(other -> !other.getId().equals(book.getId()))
                .ifPresent(other -> {
                    throw new BusinessException("A book with this ISBN already exists");
                });

        int onLoan = book.getTotalCopies() - book.getAvailableCopies();
        if (form.getTotalCopies() < onLoan) {
            throw new BusinessException("Copies cannot be less than " + onLoan + ": they are reserved or on loan");
        }

        Genre genre = genreRepository.findById(form.getGenreId())
                .orElseThrow(() -> new BusinessException("Genre not found"));

        book.setTitle(form.getTitle().trim());
        book.setAuthor(form.getAuthor().trim());
        book.setIsbn(isbn);
        book.setGenre(genre);
        book.setDescription(blankToNull(form.getDescription()));
        book.setShelfLocation(blankToNull(form.getShelfLocation()));
        book.setCoverUrl(blankToNull(form.getCoverUrl()));
        book.setTotalCopies(form.getTotalCopies());
        book.setAvailableCopies(form.getTotalCopies() - onLoan);
    }

    private static Specification<Book> matches(String query, Long genreId, boolean availableOnly) {
        return (root, criteria, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String text = query.trim().toLowerCase(Locale.ROOT);
                List<Predicate> fields = new ArrayList<>();
                fields.add(cb.like(cb.lower(root.get("title")), pattern(text), '\\'));
                fields.add(cb.like(cb.lower(root.get("author")), pattern(text), '\\'));
                String isbn = text.replace("-", "").toUpperCase(Locale.ROOT);
                if (!isbn.isBlank()) {
                    fields.add(cb.like(root.get("isbn"), pattern(isbn), '\\'));
                }
                filters.add(cb.or(fields.toArray(Predicate[]::new)));
            }
            if (genreId != null) {
                filters.add(cb.equal(root.get("genre").get("id"), genreId));
            }
            if (availableOnly) {
                filters.add(cb.greaterThan(root.get("availableCopies"), 0));
            }
            return cb.and(filters.toArray(Predicate[]::new));
        };
    }

    private static String pattern(String text) {
        return "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
