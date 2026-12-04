package kz.learning.books;

import jakarta.persistence.*;

/** Entity: один объект Book соответствует одной строке таблицы books. */
@Entity
@Table(name = "books")
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String author;

    @Column(nullable = false)
    private boolean read;

    protected Book() {
        // Пустой конструктор нужен Hibernate для чтения объектов из базы.
    }

    public Book(String title, String author, boolean read) {
        update(title, author, read);
    }

    public void update(String title, String author, boolean read) {
        this.title = title;
        this.author = author;
        this.read = read;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public boolean isRead() { return read; }
}
