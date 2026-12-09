package kz.learning.books.infrastructure.persistence.entity;

import jakarta.persistence.*;

import java.util.UUID;

/** JPA representation of a book, mapped to the existing books table. */
@Entity
@Table(name = "books")
public class BookEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = true)
    private UUID created_by;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String author;

    @Column(nullable = false)
    private boolean read;

    protected BookEntity() { }

    public BookEntity(Long id, String title, String author, UUID created_by, boolean read) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.created_by = created_by;
        this.read = read;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public UUID getCreatedBy() { return  created_by; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}
