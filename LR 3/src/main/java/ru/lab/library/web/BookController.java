package ru.lab.library.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.lab.library.entity.Book;
import ru.lab.library.service.AuthorService;
import ru.lab.library.service.BookService;
import ru.lab.library.service.BusinessException;

@Controller
@RequestMapping("/books")
public class BookController {
    private final AuthorService authors;
    private final BookService books;

    public BookController(AuthorService authors, BookService books) {
        this.authors = authors;
        this.books = books;
    }

    @InitBinder("book")
    void fields(WebDataBinder binder) {
        binder.setAllowedFields("title", "genre", "publishYear", "pages", "author.id");
    }

    @GetMapping
    String list(Model model) {
        model.addAttribute("books", books.findAll());
        return "books";
    }

    @GetMapping({"/new", "/{id}/edit"})
    String form(@PathVariable(required = false) Long id, Model model) {
        Book book = id == null ? new Book() : books.findById(id);
        if (book == null) {
            throw new BusinessException("Книга не найдена");
        }
        model.addAttribute("book", book);
        return showForm(model);
    }

    private String showForm(Model model) {
        model.addAttribute("authors", authors.findAll());
        return "book-form";
    }

    @PostMapping({"/new", "/{id}/edit"})
    String save(@PathVariable(required = false) Long id,
                @Valid @ModelAttribute("book") Book book, BindingResult errors,
                Model model, RedirectAttributes flash) {
        book.setId(id);
        if (book.getAuthor() != null && book.getAuthor().getId() == null
                && !errors.hasFieldErrors("author.id")) {
            errors.rejectValue("author.id", "required", "Выберите автора");
        }
        if (errors.hasErrors()) {
            return showForm(model);
        }
        try {
            if (id == null) {
                books.create(book, book.getAuthor().getId());
            } else {
                books.update(book, book.getAuthor().getId());
            }
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return showForm(model);
        }
        flash.addFlashAttribute("message", "Книга сохранена");
        return "redirect:/books";
    }

    @PostMapping("/{id}/delete")
    String delete(@PathVariable Long id, RedirectAttributes flash) {
        books.delete(id);
        flash.addFlashAttribute("message", "Книга удалена");
        return "redirect:/books";
    }

    @ExceptionHandler(BusinessException.class)
    String handleError(BusinessException ex, RedirectAttributes flash) {
        flash.addFlashAttribute("error", ex.getMessage());
        return "redirect:/books";
    }
}
