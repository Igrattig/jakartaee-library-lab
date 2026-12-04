package ru.lab.library.service;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.lab.library.entity.Author;

import java.util.List;

/**
 * БИЗНЕС-СЛОЙ. Сессионный EJB без состояния для работы с авторами.
 * <p>
 * Каждый public-метод выполняется в транзакции, которую открывает и закрывает EJB-контейнер
 * (по умолчанию TransactionAttributeType.REQUIRED). EntityManager внедряет сервер.
 */
@Stateless
public class AuthorService {

    @PersistenceContext(unitName = "libraryPU")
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
    }

    public Author update(Author author) {
        if (em.find(Author.class, author.getId()) == null) {
            throw new BusinessException("Автор уже удалён — изменения не сохранены");
        }
        return em.merge(author);   // переносит значения из формы в запись БД
    }

    /**
     * Удаление автора. Бизнес-правило: нельзя удалить автора, у которого есть книги —
     * иначе книги остались бы без автора.
     */
    public void delete(Long id) {
        Author author = em.find(Author.class, id);
        if (author == null) {
            throw new BusinessException("Автор не найден — возможно, его уже удалили");
        }
        long bookCount = em.createNamedQuery("Book.countByAuthor", Long.class)
                .setParameter("authorId", id)
                .getSingleResult();
        if (bookCount > 0) {
            throw new BusinessException("Нельзя удалить автора «" + author.getFullName()
                    + "»: у него есть книги (" + bookCount + " шт.). Сначала удалите их или укажите у них другого автора.");
        }
        em.remove(author);
    }
}
