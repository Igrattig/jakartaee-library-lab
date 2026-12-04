package ru.lab.library.web;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import ru.lab.library.entity.Author;
import ru.lab.library.service.AuthorService;
import ru.lab.library.service.BusinessException;

import java.io.Serializable;
import java.util.List;

/**
 * СЛОЙ ПРЕДСТАВЛЕНИЯ. Бин для страниц authors.xhtml (список) и author-form.xhtml (форма).
 * <p>
 * Сам с базой данных не работает — вызывает EJB бизнес-слоя ({@link AuthorService}).
 * {@code @Named} делает бин доступным на страницах как #{authorBean};
 * {@code @ViewScoped} — бин живёт, пока пользователь остаётся на одной странице.
 */
@Named
@ViewScoped
public class AuthorBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private AuthorService authorService;

    private List<Author> authors;          // строки таблицы на authors.xhtml
    private Long id;                       // параметр адреса author-form.xhtml?id=…
    private Author author = new Author();  // объект, который редактирует форма

    public List<Author> getAuthors() {
        if (authors == null) {
            authors = authorService.findAllWithBooks();
        }
        return authors;
    }

    /** Вызывается перед показом формы (f:viewAction). Если в адресе есть id — загружаем автора для редактирования. */
    public String load() {
        if (id == null) {
            return null;                   // новый автор — пустая форма
        }
        author = authorService.findById(id);
        if (author == null) {
            Messages.error("Автор с id=" + id + " не найден");
            return "authors?faces-redirect=true";
        }
        return null;
    }

    /** Кнопка «Сохранить»: новый автор добавляется, существующий — обновляется. */
    public String save() {
        try {
            if (author.getId() == null) {
                authorService.create(author);
                Messages.info("Автор «" + author.getFullName() + "» добавлен");
            } else {
                authorService.update(author);
                Messages.info("Изменения сохранены");
            }
            return "authors?faces-redirect=true";
        } catch (BusinessException e) {
            Messages.errorNow(e.getMessage());
            return null;                   // остаёмся на форме
        }
    }

    /** Кнопка «Удалить» в строке таблицы. */
    public String delete(Long authorId) {
        try {
            authorService.delete(authorId);
            Messages.info("Автор удалён");
        } catch (BusinessException e) {
            Messages.error(e.getMessage());
        }
        return "authors?faces-redirect=true";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Author getAuthor() {
        return author;
    }
}
