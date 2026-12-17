package kz.libratrack.service;

import kz.libratrack.dto.BookForm;
import kz.libratrack.entity.Book;
import kz.libratrack.entity.Genre;
import kz.libratrack.exception.BusinessException;
import kz.libratrack.exception.NotFoundException;
import kz.libratrack.repository.BookRepository;
import kz.libratrack.repository.GenreRepository;
import kz.libratrack.repository.LoanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private GenreRepository genreRepository;
    @Mock
    private LoanRepository loanRepository;
    @InjectMocks
    private BookService bookService;

    private BookForm form;

    @BeforeEach
    void setUp() {
        form = new BookForm();
        form.setTitle(" Clean Code ");
        form.setAuthor("Robert C. Martin");
        form.setIsbn("978-0132350884");
        form.setTotalCopies(3);
        form.setGenreId(1L);
    }

    @Test
    void createSavesBookWithAllCopiesAvailable() {
        when(genreRepository.findById(1L)).thenReturn(Optional.of(new Genre(1L, "Computer Science")));
        when(bookRepository.save(any(Book.class))).thenAnswer(call -> call.getArgument(0));

        Book book = bookService.create(form);

        assertThat(book.getTitle()).isEqualTo("Clean Code");
        assertThat(book.getIsbn()).isEqualTo("9780132350884");
        assertThat(book.getAvailableCopies()).isEqualTo(3);
    }

    @Test
    void createFailsWhenIsbnExists() {
        when(bookRepository.findByIsbn("9780132350884")).thenReturn(Optional.of(Book.builder().id(5L).build()));

        assertThatThrownBy(() -> bookService.create(form))
                .isInstanceOf(BusinessException.class).hasMessageContaining("ISBN");
        verify(bookRepository, never()).save(any());
    }

    @Test
    void updateKeepsCopiesThatAreOnLoan() {
        Book book = Book.builder().id(5L).totalCopies(4).availableCopies(2).build();
        when(bookRepository.findById(5L)).thenReturn(Optional.of(book));
        when(genreRepository.findById(1L)).thenReturn(Optional.of(new Genre(1L, "Computer Science")));

        bookService.update(5L, form);

        assertThat(book.getTotalCopies()).isEqualTo(3);
        assertThat(book.getAvailableCopies()).isEqualTo(1);
    }

    @Test
    void updateFailsWhenCopiesAreLessThanOnLoan() {
        form.setTotalCopies(1);
        when(bookRepository.findById(5L))
                .thenReturn(Optional.of(Book.builder().id(5L).totalCopies(4).availableCopies(2).build()));

        assertThatThrownBy(() -> bookService.update(5L, form))
                .isInstanceOf(BusinessException.class).hasMessageContaining("less than 2");
    }

    @Test
    void deleteFailsWhenBookHasLoans() {
        when(bookRepository.findById(5L)).thenReturn(Optional.of(Book.builder().id(5L).build()));
        when(loanRepository.existsByBookId(5L)).thenReturn(true);

        assertThatThrownBy(() -> bookService.delete(5L)).isInstanceOf(BusinessException.class);
        verify(bookRepository, never()).delete(any(Book.class));
    }

    @Test
    void getByIdFailsForUnknownBook() {
        when(bookRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getById(404L)).isInstanceOf(NotFoundException.class);
    }
}
