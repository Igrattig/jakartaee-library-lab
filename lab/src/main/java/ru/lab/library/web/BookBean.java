package ru.lab.library.web;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import ru.lab.library.entity.Author;
import ru.lab.library.entity.Book;
import ru.lab.library.service.AuthorService;
import ru.lab.library.service.BookService;
import ru.lab.library.service.BusinessException;

import java.io.Serializable;
import java.util.List;

/**
 * СЛОЙ ПРЕДСТАВЛЕНИЯ. Бин для страниц books.xhtml (список) и book-form.xhtml (форма).
 */
@Named
@ViewScoped
public class BookBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private BookService bookService;

    @EJB
    private AuthorService authorService;

    private List<Book> books;          // строки таблицы на books.xhtml
    private List<Author> authors;      // варианты выпадающего списка «Автор»
    private Long id;                   // параметр адреса book-form.xhtml?id=…
    private Long authorId;             // id автора, выбранного в выпадающем списке
    private Book book = new Book();    // объект, который редактирует форма

    public List<Book> getBooks() {
        if (books == null) {
            books = bookService.findAll();
        }
        return books;
    }

    public List<Author> getAuthors() {
        if (authors == null) {
            authors = authorService.findAll();
        }
        return authors;
    }

    /** Вызывается перед показом формы (f:viewAction). Если в адресе есть id — загружаем книгу. */
    public String load() {
        if (id == null) {
            return null;
        }
        book = bookService.findById(id);
        if (book == null) {
            Messages.error("Книга с id=" + id + " не найдена");
            return "books?faces-redirect=true";
        }
        authorId = book.getAuthor().getId();
        return null;
    }

    public String save() {
        try {
            if (book.getId() == null) {
                bookService.create(book, authorId);
                Messages.info("Книга «" + book.getTitle() + "» добавлена");
            } else {
                bookService.update(book, authorId);
                Messages.info("Изменения сохранены");
            }
            return "books?faces-redirect=true";
        } catch (BusinessException e) {
            Messages.errorNow(e.getMessage());
            authors = null;                // перечитать список авторов (вдруг выбранного удалили)
            return null;                   // остаёмся на форме
        }
    }

    public String delete(Long bookId) {
        try {
            bookService.delete(bookId);
            Messages.info("Книга удалена");
        } catch (BusinessException e) {
            Messages.error(e.getMessage());
        }
        return "books?faces-redirect=true";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public Book getBook() {
        return book;
    }
}
