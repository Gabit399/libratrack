package kz.libratrack.controller.api;

import jakarta.validation.Valid;
import kz.libratrack.dto.BookDto;
import kz.libratrack.dto.BookForm;
import kz.libratrack.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookRestController {

    private final BookService bookService;

    @GetMapping
    public List<BookDto> search(@RequestParam(required = false) String q,
                                @RequestParam(required = false) Long genre,
                                @RequestParam(defaultValue = "false") boolean available) {
        return bookService.search(q, genre, available).stream().map(BookDto::from).toList();
    }

    @GetMapping("/{id}")
    public BookDto getById(@PathVariable Long id) {
        return BookDto.from(bookService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookDto create(@Valid @RequestBody BookForm form) {
        return BookDto.from(bookService.create(form));
    }

    @PutMapping("/{id}")
    public BookDto update(@PathVariable Long id, @Valid @RequestBody BookForm form) {
        return BookDto.from(bookService.update(id, form));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        bookService.delete(id);
    }
}
