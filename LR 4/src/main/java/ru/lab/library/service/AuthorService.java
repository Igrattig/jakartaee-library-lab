package ru.lab.library.service;

import ru.lab.library.jms.ChangePublisher;
import static ru.lab.library.jms.Change.Operation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.lab.library.entity.Author;

import java.util.List;

@Service
@Transactional
public class AuthorService {

    private final ChangePublisher changes;

    public AuthorService(ChangePublisher changes) {
        this.changes = changes;
    }

    @PersistenceContext
    private EntityManager em;

    /** Все авторы по алфавиту — для выпадающего списка в форме книги. */
    public List<Author> findAll() {
        return em.createNamedQuery("Author.findAll", Author.class).getResultList();
    }

    /** Все авторы вместе с книгами — для таблицы авторов (там выводится число книг). */
    public List<Author> findAllWithBooks() {
        return em.createNamedQuery("Author.findAllWithBooks", Author.class).getResultList();
    }

    public Author findById(Long id) {
        return em.find(Author.class, id);
    }

    public void create(Author author) {
        em.persist(author);
        changes.record(INSERT, author);
    }

    public Author update(Author author) {
        if (em.find(Author.class, author.getId()) == null) {
            throw new RecordNotFoundException("Автор уже удалён — изменения не сохранены");
        }
        Author saved = em.merge(author);
        changes.record(UPDATE, saved);
        return saved;
    }

    /**
     * Удаление автора. Бизнес-правило: нельзя удалить автора, у которого есть книги —
     * иначе книги остались бы без автора.
     */
    public void delete(Long id) {
        Author author = em.find(Author.class, id);
        if (author == null) {
            throw new RecordNotFoundException("Автор не найден — возможно, его уже удалили");
        }
        long bookCount = em.createNamedQuery("Book.countByAuthor", Long.class)
                .setParameter("authorId", id)
                .getSingleResult();
        if (bookCount > 0) {
            throw new BusinessException("Нельзя удалить автора «" + author.getFullName()
                    + "»: у него есть книги (" + bookCount + " шт.). Сначала удалите их или укажите у них другого автора.");
        }
        em.remove(author);
        changes.record(DELETE, author);
    }
}
