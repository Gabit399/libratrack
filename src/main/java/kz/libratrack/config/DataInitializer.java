package kz.libratrack.config;

import kz.libratrack.entity.Book;
import kz.libratrack.entity.Genre;
import kz.libratrack.entity.Loan;
import kz.libratrack.entity.LoanStatus;
import kz.libratrack.entity.Role;
import kz.libratrack.entity.User;
import kz.libratrack.repository.BookRepository;
import kz.libratrack.repository.GenreRepository;
import kz.libratrack.repository.LoanRepository;
import kz.libratrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
@ConditionalOnProperty("app.demo-data")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "password123";

    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;
    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0 || bookRepository.count() > 0) {
            return;
        }

        Genre cs = genre("Computer Science");
        Genre fiction = genre("Fiction");
        Genre history = genre("History");
        genre("Science");

        Book cleanCode = book("Clean Code", "Robert C. Martin", "9780132350884", 3, "Hall B · Shelf 12", cs,
                "Principles, patterns and practices of writing readable and maintainable code.");
        book("Spring in Action", "Craig Walls", "9781617297571", 4, "Hall B · Shelf 14", cs,
                "A hands-on guide to Spring Boot, Spring MVC, Spring Data JPA and Spring Security.");
        Book effectiveJava = book("Effective Java", "Joshua Bloch", "9780134685991", 2, "Hall B · Shelf 13", cs,
                "Best practices for the Java platform, presented as short self-contained items.");
        Book patterns = book("Design Patterns", "Erich Gamma et al.", "9780201633610", 4, "Hall B · Shelf 15", cs,
                "A catalog of 23 classic solutions to common object-oriented design problems.");
        book("Database System Concepts", "Abraham Silberschatz", "9780078022159", 5, "Hall B · Shelf 18", cs,
                "Relational model, SQL, database design, transactions and storage.");
        book("The Pragmatic Programmer", "David Thomas, Andrew Hunt", "9780135957059", 1, "Hall B · Shelf 16", cs,
                "Practical advice on software craftsmanship and career growth.");
        book("1984", "George Orwell", "9780451524935", 2, "Hall A · Shelf 7", fiction,
                "A novel about totalitarianism, surveillance and the control of truth.");
        book("The Little Prince", "Antoine de Saint-Exupéry", "9780156012195", 3, "Hall A · Shelf 5", fiction,
                "A poetic tale about friendship, love and what really matters.");
        book("Sapiens", "Yuval Noah Harari", "9780062316097", 2, "Hall C · Shelf 2", history,
                "A brief history of humankind from the Stone Age to the present day.");

        user("Librarian", "librarian@libratrack.kz", null, Role.LIBRARIAN);
        User reader = user("Aruzhan Bekova", "reader@libratrack.kz", "220103045", Role.READER);
        User second = user("Daniyar Seitkali", "daniyar@libratrack.kz", "220103112", Role.READER);

        LocalDateTime now = LocalDateTime.now(clock);
        loan(reader, cleanCode, LoanStatus.BORROWED, now.minusDays(6));
        loan(reader, effectiveJava, LoanStatus.OVERDUE, now.minusDays(20));
        loan(reader, patterns, LoanStatus.RETURNED, now.minusDays(45));
        loan(second, patterns, LoanStatus.RESERVED, now.minusDays(1));
    }

    private Genre genre(String name) {
        return genreRepository.save(Genre.builder().name(name).build());
    }

    private Book book(String title, String author, String isbn, int copies, String shelf, Genre genre,
                      String description) {
        return bookRepository.save(Book.builder()
                .title(title).author(author).isbn(isbn)
                .totalCopies(copies).availableCopies(copies)
                .shelfLocation(shelf).genre(genre).description(description)
                .build());
    }

    private User user(String fullName, String email, String studentId, Role role) {
        return userRepository.save(User.builder()
                .fullName(fullName).email(email).studentId(studentId).role(role)
                .password(passwordEncoder.encode(DEMO_PASSWORD))
                .build());
    }

    private void loan(User user, Book book, LoanStatus status, LocalDateTime reservedAt) {
        Loan loan = Loan.builder().user(user).book(book).status(status).reservedAt(reservedAt).build();
        if (status != LoanStatus.RESERVED) {
            loan.setIssuedAt(reservedAt);
            loan.setDueDate(reservedAt.toLocalDate().plusDays(14));
        }
        if (status == LoanStatus.RETURNED) {
            loan.setReturnedAt(reservedAt.plusDays(10));
        } else {
            book.setAvailableCopies(book.getAvailableCopies() - 1);
        }
        loanRepository.save(loan);
    }
}
