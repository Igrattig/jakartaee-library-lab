package ru.lab.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * СЛОЙ ДАННЫХ. Сущность «Книга» — строка таблицы {@code book}.
 * Каждая книга принадлежит ровно одному автору (внешний ключ book.author_id).
 */
@Entity
@Table(name = "book")
@NamedQueries({
        @NamedQuery(name = "Book.findAll",
                query = "SELECT b FROM Book b JOIN FETCH b.author ORDER BY b.title"),
        @NamedQuery(name = "Book.countByAuthor",
                query = "SELECT COUNT(b) FROM Book b WHERE b.author.id = :authorId")
})
public class Book implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Укажите название книги")
    @Size(max = 200, message = "Название — не длиннее 200 символов")
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Size(max = 50, message = "Жанр — не длиннее 50 символов")
    @Column(name = "genre", length = 50)
    private String genre;

    @Min(value = 1450, message = "Год издания — от 1450 до 2100")
    @Max(value = 2100, message = "Год издания — от 1450 до 2100")
    @Column(name = "publish_year")
    private Integer publishYear;

    @Positive(message = "Количество страниц должно быть больше нуля")
    @Column(name = "pages")
    private Integer pages;

    /** Владелец связи: столбец author_id ссылается на author.id. */
    @NotNull(message = "Выберите автора")
    @ManyToOne(optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private Author author;

    public Book() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public Integer getPublishYear() {
        return publishYear;
    }

    public void setPublishYear(Integer publishYear) {
        this.publishYear = publishYear;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public Author getAuthor() {
        return author;
    }

    public void setAuthor(Author author) {
        this.author = author;
    }

    @Override
    public String toString() {
        return "Book{id=" + id + ", title='" + title + "'}";
    }
}
