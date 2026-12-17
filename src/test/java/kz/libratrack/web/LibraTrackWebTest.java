package kz.libratrack.web;

import kz.libratrack.entity.Book;
import kz.libratrack.entity.Loan;
import kz.libratrack.entity.LoanStatus;
import kz.libratrack.repository.BookRepository;
import kz.libratrack.repository.LoanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LibraTrackWebTest {

    private static final String READER = "reader@libratrack.kz";
    private static final String LIBRARIAN = "librarian@libratrack.kz";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private LoanRepository loanRepository;

    @Test
    void guestIsSentToLogin() throws Exception {
        mvc.perform(get("/books")).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/api/books")).andExpect(status().isUnauthorized());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void newReaderCanRegisterAndSignIn() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "New Reader").param("email", "New@University.kz")
                        .param("studentId", "230101001").param("password", "password123"))
                .andExpect(redirectedUrl("/login"));

        mvc.perform(formLogin("/login").user("email", "new@university.kz").password("password123"))
                .andExpect(authenticated().withRoles("READER"));
        mvc.perform(formLogin("/login").user("email", "new@university.kz").password("wrong-password"))
                .andExpect(unauthenticated());
    }

    @Test
    void registrationShowsValidationErrors() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "").param("email", READER).param("studentId", "1").param("password", "123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enter your full name")))
                .andExpect(content().string(containsString("Password must be at least 8 characters")));
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "Copy").param("email", READER).param("studentId", "1")
                        .param("password", "password123"))
                .andExpect(content().string(containsString("An account with this email already exists")));
    }

    @Test
    void readerSeesReaderPagesOnly() throws Exception {
        for (String page : new String[]{"/books", "/books/" + book("1984").getId(), "/loans", "/profile"}) {
            mvc.perform(get(page).with(reader())).andExpect(status().isOk());
        }
        mvc.perform(get("/admin").with(reader())).andExpect(status().isForbidden());
        mvc.perform(get("/admin/books/new").with(reader())).andExpect(status().isForbidden());
        mvc.perform(get("/books/999999").with(reader())).andExpect(status().isNotFound());
    }

    @Test
    void librarianSeesLibrarianPages() throws Exception {
        String edit = "/admin/books/" + book("1984").getId() + "/edit";
        for (String page : new String[]{"/admin", "/admin/books", "/admin/books/new", edit, "/books", "/profile"}) {
            mvc.perform(get(page).with(librarian())).andExpect(status().isOk());
        }
        mvc.perform(get("/loans").with(librarian())).andExpect(status().isForbidden());
    }

    @Test
    void catalogIsSearchable() throws Exception {
        mvc.perform(get("/api/books").param("q", "ORWELL").with(reader()))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].title").value("1984"));
        mvc.perform(get("/api/books").param("q", "978-0451524935").with(reader())).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/books").param("q", "%").with(reader())).andExpect(jsonPath("$", hasSize(0)));

        book("1984").setAvailableCopies(0);
        mvc.perform(get("/api/books").param("q", "1984").param("available", "true").with(reader()))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void loanGoesThroughTheWholeCycle() throws Exception {
        Book book = book("1984");
        mvc.perform(post("/api/loans").with(reader()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"bookId\": " + book.getId() + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("RESERVED"));
        assertThat(book.getAvailableCopies()).isEqualTo(1);

        Loan loan = loanRepository.findByStatusOrderByReservedAt(LoanStatus.RESERVED).stream()
                .filter(item -> item.getBook().equals(book)).findFirst().orElseThrow();

        mvc.perform(post("/admin/loans/{id}/issue", loan.getId()).with(librarian()).with(csrf()))
                .andExpect(redirectedUrl("/admin"));
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.BORROWED);

        mvc.perform(post("/loans/{id}/cancel", loan.getId()).with(reader()).with(csrf()))
                .andExpect(redirectedUrl("/loans")).andExpect(flash().attributeExists("error"));
        mvc.perform(post("/loans/{id}/extend", loan.getId()).with(reader()).with(csrf()))
                .andExpect(redirectedUrl("/loans")).andExpect(flash().attributeExists("success"));

        mvc.perform(patch("/api/loans/{id}/return", loan.getId()).with(reader()).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/loans/{id}/return", loan.getId()).with(librarian()).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RETURNED"));
        assertThat(book.getAvailableCopies()).isEqualTo(2);
    }

    @Test
    void librarianManagesBooks() throws Exception {
        mvc.perform(post("/admin/books").with(librarian()).with(csrf()).param("title", "").param("isbn", "123"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Enter the title")));

        String genreId = book("1984").getGenre().getId().toString();
        mvc.perform(post("/admin/books").with(librarian()).with(csrf())
                        .param("title", "Animal Farm").param("author", "George Orwell").param("isbn", "978-0451526342")
                        .param("totalCopies", "2").param("genreId", genreId))
                .andExpect(redirectedUrl("/admin/books"));

        Book created = book("Animal Farm");
        mvc.perform(delete("/api/books/{id}", created.getId()).with(librarian()).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/books/{id}", book("Clean Code").getId()).with(librarian()).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void apiProtectsDataAndReportsErrors() throws Exception {
        mvc.perform(post("/api/books").with(reader()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/loans").with(reader())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"bookId\": 1}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/books").with(httpBasic(LIBRARIAN, "password123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.title").exists());
        mvc.perform(get("/api/books/999999").with(reader()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Book not found"));
    }

    private Book book(String title) {
        return bookRepository.findAll().stream()
                .filter(book -> book.getTitle().equals(title)).findFirst().orElseThrow();
    }

    private static UserRequestPostProcessor reader() {
        return user(READER).roles("READER");
    }

    private static UserRequestPostProcessor librarian() {
        return user(LIBRARIAN).roles("LIBRARIAN");
    }
}
