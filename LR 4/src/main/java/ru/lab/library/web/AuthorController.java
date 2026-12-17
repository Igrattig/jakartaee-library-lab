package ru.lab.library.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.lab.library.entity.Author;
import ru.lab.library.service.AuthorService;
import ru.lab.library.service.BusinessException;

@Controller
@RequestMapping("/authors")
public class AuthorController {
    private final AuthorService authors;

    public AuthorController(AuthorService authors) {
        this.authors = authors;
    }

    @InitBinder("author")
    void fields(WebDataBinder binder) {
        binder.setAllowedFields("fullName", "country", "birthYear");
    }

    @GetMapping
    String list(Model model) {
        model.addAttribute("authors", authors.findAllWithBooks());
        return "authors";
    }

    @GetMapping({"/new", "/{id}/edit"})
    String form(@PathVariable(required = false) Long id, Model model) {
        Author author = id == null ? new Author() : authors.findById(id);
        if (author == null) {
            throw new BusinessException("Автор не найден");
        }
        model.addAttribute("author", author);
        return showForm(model);
    }

    private String showForm(Model model) {
        return "author-form";
    }

    @PostMapping({"/new", "/{id}/edit"})
    String save(@PathVariable(required = false) Long id,
                @Valid @ModelAttribute("author") Author author, BindingResult errors,
                Model model, RedirectAttributes flash) {
        author.setId(id);
        if (errors.hasErrors()) {
            return showForm(model);
        }
        try {
            if (id == null) {
                authors.create(author);
            } else {
                authors.update(author);
            }
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return showForm(model);
        }
        flash.addFlashAttribute("message", "Автор сохранён");
        return "redirect:/authors";
    }

    @PostMapping("/{id}/delete")
    String delete(@PathVariable Long id, RedirectAttributes flash) {
        authors.delete(id);
        flash.addFlashAttribute("message", "Автор удалён");
        return "redirect:/authors";
    }

    @ExceptionHandler(BusinessException.class)
    String handleError(BusinessException ex, RedirectAttributes flash) {
        flash.addFlashAttribute("error", ex.getMessage());
        return "redirect:/authors";
    }
}
