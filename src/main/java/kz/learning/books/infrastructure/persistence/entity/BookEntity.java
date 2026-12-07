package kz.learning.books.infrastructure.persistence.entity;

import jakarta.persistence.*;

/** JPA representation of a book, mapped to the existing books table. */
@Entity
@Table(name = "books")
public class BookEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String author;

    @Column(nullable = false)
    private boolean read;

    protected BookEntity() {
        // Required by Hibernate.
    }

    public BookEntity(Long id, String title, String author, boolean read) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.read = read;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public boolean isRead() { return read; }
}
