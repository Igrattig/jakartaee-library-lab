package ru.lab.library.service;

import ru.lab.library.jms.ChangePublisher;
import static ru.lab.library.jms.Change.Operation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.lab.library.entity.Author;
import ru.lab.library.entity.Book;

import java.util.List;

@Service
@Transactional
public class BookService {

    private final ChangePublisher changes;

    public BookService(ChangePublisher changes) {
        this.changes = changes;
    }

    @PersistenceContext
    private EntityManager em;

    /** Все книги по алфавиту вместе с авторами. */
    public List<Book> findAll() {
        return em.createNamedQuery("Book.findAll", Book.class).getResultList();
    }

    public List<Book> findByAuthor(Long authorId) {
        return em.createQuery("SELECT b FROM Book b WHERE b.author.id = :id ORDER BY b.title", Book.class)
                .setParameter("id", authorId).getResultList();
    }

    public Book findById(Long id) {
        return em.find(Book.class, id);
    }

    /** Добавление книги: автор выбирается по id из выпадающего списка. */
    public void create(Book book, Long authorId) {
        book.setAuthor(findAuthor(authorId));
        em.persist(book);
        changes.record(INSERT, book);
    }

    public Book update(Book book, Long authorId) {
        if (em.find(Book.class, book.getId()) == null) {
            throw new RecordNotFoundException("Книга уже удалена — изменения не сохранены");
        }
        book.setAuthor(findAuthor(authorId));
        Book saved = em.merge(book);
        changes.record(UPDATE, saved);
        return saved;
    }

    public void delete(Long id) {
        Book book = em.find(Book.class, id);
        if (book == null) {
            throw new RecordNotFoundException("Книга не найдена — возможно, её уже удалили");
        }
        em.remove(book);
        changes.record(DELETE, book);
    }

    private Author findAuthor(Long authorId) {
        Author author = authorId == null ? null : em.find(Author.class, authorId);
        if (author == null) {
            throw new BusinessException("Выбранный автор не найден — возможно, его удалили");
        }
        return author;
    }
}
