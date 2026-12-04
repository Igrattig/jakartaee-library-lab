package ru.lab.library.service;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.lab.library.entity.Author;
import ru.lab.library.entity.Book;

import java.util.List;

/**
 * БИЗНЕС-СЛОЙ. Сессионный EJB без состояния для работы с книгами.
 */
@Stateless
public class BookService {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    /** Все книги по алфавиту вместе с авторами. */
    public List<Book> findAll() {
        return em.createNamedQuery("Book.findAll", Book.class).getResultList();
    }

    public Book findById(Long id) {
        return em.find(Book.class, id);
    }

    /** Добавление книги: автор выбирается по id из выпадающего списка. */
    public void create(Book book, Long authorId) {
        book.setAuthor(findAuthor(authorId));
        em.persist(book);
    }

    public Book update(Book book, Long authorId) {
        if (em.find(Book.class, book.getId()) == null) {
            throw new BusinessException("Книга уже удалена — изменения не сохранены");
        }
        book.setAuthor(findAuthor(authorId));
        return em.merge(book);
    }

    public void delete(Long id) {
        Book book = em.find(Book.class, id);
        if (book == null) {
            throw new BusinessException("Книга не найдена — возможно, её уже удалили");
        }
        em.remove(book);
    }

    private Author findAuthor(Long authorId) {
        Author author = authorId == null ? null : em.find(Author.class, authorId);
        if (author == null) {
            throw new BusinessException("Выбранный автор не найден — возможно, его удалили");
        }
        return author;
    }
}
