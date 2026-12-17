package ru.lab.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * СЛОЙ ДАННЫХ. Сущность «Автор» — строка таблицы {@code author}.
 * <p>
 * Это Java Bean (private-поля, public-конструктор без параметров, геттеры/сеттеры, Serializable),
 * размеченный аннотациями Jakarta Persistence: поэтому его умеет сохранять и загружать EntityManager.
 * Аннотации Bean Validation (@NotBlank, @Size …) проверяются и контроллером Spring MVC, и JPA перед записью в БД.
 */
@Entity
@Table(name = "author")
@NamedQueries({
        @NamedQuery(name = "Author.findAll",
                query = "SELECT a FROM Author a ORDER BY a.fullName"),
        // LEFT JOIN FETCH сразу подгружает книги: в таблице авторов показываем их количество
        @NamedQuery(name = "Author.findAllWithBooks",
                query = "SELECT DISTINCT a FROM Author a LEFT JOIN FETCH a.books ORDER BY a.fullName")
})
public class Author implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id выдаёт сама PostgreSQL (GENERATED … AS IDENTITY)
    private Long id;

    @NotBlank(message = "Укажите ФИО автора")
    @Size(max = 150, message = "ФИО — не длиннее 150 символов")
    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Size(max = 100, message = "Страна — не длиннее 100 символов")
    @Column(name = "country", length = 100)
    private String country;

    @Min(value = 1000, message = "Год рождения — от 1000 до 2100")
    @Max(value = 2100, message = "Год рождения — от 1000 до 2100")
    @Column(name = "birth_year")
    private Integer birthYear;

    /** Обратная сторона связи «один автор — много книг». Владелец связи — поле Book.author. */
    @OneToMany(mappedBy = "author")
    @OrderBy("title")
    private List<Book> books = new ArrayList<>();

    public Author() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public Integer getBirthYear() {
        return birthYear;
    }

    public void setBirthYear(Integer birthYear) {
        this.birthYear = birthYear;
    }

    public List<Book> getBooks() {
        return books;
    }

    public void setBooks(List<Book> books) {
        this.books = books;
    }

    @Override
    public String toString() {
        return "Author{id=" + id + ", fullName='" + fullName + "'}";
    }
}
