package ru.lab.library.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.lab.library.entity.Author;
import ru.lab.library.entity.Book;
import ru.lab.library.service.AuthorService;
import ru.lab.library.service.BookService;
import ru.lab.library.service.RecordNotFoundException;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import tools.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(value = "/api", produces = {"application/json", "application/xml"})
public class LibraryApi {
    private final AuthorService authors;
    private final BookService books;

    public LibraryApi(AuthorService authors, BookService books) {
        this.authors = authors;
        this.books = books;
    }

    // Связь передаётся через authorId, без рекурсивной сериализации сущностей JPA.
    @JacksonXmlRootElement(localName = "author")
    record AuthorData(Long id,
                      @NotBlank(message = "Укажите ФИО автора") @Size(max = 150) String fullName,
                      @Size(max = 100) String country,
                      @Min(1000) @Max(2100) Integer birthYear) {
        static AuthorData from(Author a) {
            return new AuthorData(a.getId(), a.getFullName(), a.getCountry(), a.getBirthYear());
        }

        Author entity(Long pathId) {
            Author a = new Author();
            a.setId(pathId);
            a.setFullName(fullName);
            a.setCountry(country);
            a.setBirthYear(birthYear);
            return a;
        }
    }

    @JacksonXmlRootElement(localName = "book")
    record BookData(Long id,
                    @NotBlank(message = "Укажите название книги") @Size(max = 200) String title,
                    @Size(max = 50) String genre,
                    @Min(1450) @Max(2100) Integer publishYear,
                    @Positive Integer pages,
                    @NotNull(message = "Укажите authorId") @Positive Long authorId) {
        static BookData from(Book b) {
            return new BookData(b.getId(), b.getTitle(), b.getGenre(), b.getPublishYear(),
                    b.getPages(), b.getAuthor().getId());
        }

        Book entity(Long pathId) {
            Book b = new Book();
            b.setId(pathId);
            b.setTitle(title);
            b.setGenre(genre);
            b.setPublishYear(publishYear);
            b.setPages(pages);
            return b;
        }
    }

    @JacksonXmlRootElement(localName = "authors")
    record Authors(@JacksonXmlElementWrapper(useWrapping = false)
                   @JacksonXmlProperty(localName = "author") List<AuthorData> authors) {}

    @JacksonXmlRootElement(localName = "books")
    record Books(@JacksonXmlElementWrapper(useWrapping = false)
                 @JacksonXmlProperty(localName = "book") List<BookData> books) {
        static Books from(List<Book> rows) {
            return new Books(rows.stream().map(BookData::from).toList());
        }
    }

    @GetMapping("/authors")
    Authors authors() {
        return new Authors(authors.findAll().stream().map(AuthorData::from).toList());
    }

    @GetMapping("/authors/{id}")
    AuthorData author(@PathVariable Long id) {
        Author row = authors.findById(id);
        if (row == null) throw new RecordNotFoundException("Автор не найден");
        return AuthorData.from(row);
    }

    @GetMapping("/authors/{id}/books")
    Books byAuthor(@PathVariable Long id) {
        author(id);
        return Books.from(books.findByAuthor(id));
    }

    @PostMapping("/authors")
    ResponseEntity<AuthorData> addAuthor(@Valid @RequestBody AuthorData data) {
        Author row = data.entity(null);
        authors.create(row);
        return ResponseEntity.created(URI.create("/api/authors/" + row.getId())).body(AuthorData.from(row));
    }

    @PutMapping("/authors/{id}")
    AuthorData replaceAuthor(@PathVariable Long id, @Valid @RequestBody AuthorData data) {
        return AuthorData.from(authors.update(data.entity(id)));
    }

    @DeleteMapping("/authors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteAuthor(@PathVariable Long id) {
        authors.delete(id);
    }

    @GetMapping("/books")
    Books books() {
        return Books.from(books.findAll());
    }

    @GetMapping("/books/{id}")
    BookData book(@PathVariable Long id) {
        Book row = books.findById(id);
        if (row == null) throw new RecordNotFoundException("Книга не найдена");
        return BookData.from(row);
    }

    @PostMapping("/books")
    ResponseEntity<BookData> addBook(@Valid @RequestBody BookData data) {
        Book row = data.entity(null);
        books.create(row, data.authorId());
        return ResponseEntity.created(URI.create("/api/books/" + row.getId())).body(BookData.from(row));
    }

    @PutMapping("/books/{id}")
    BookData replaceBook(@PathVariable Long id, @Valid @RequestBody BookData data) {
        return BookData.from(books.update(data.entity(id), data.authorId()));
    }

    @DeleteMapping("/books/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBook(@PathVariable Long id) {
        books.delete(id);
    }
}
