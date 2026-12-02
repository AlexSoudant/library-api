package com.example.library.book;

import com.example.library.author.Author;
import com.example.library.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "book")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // requis par JPA, inutilisable ailleurs
public class Book extends BaseEntity {

  @Column(nullable = false)
  private String title;

  @Column(nullable = false, unique = true, length = 13)
  private String isbn;

  private Integer publicationYear;

  /** LAZY : chargé explicitement (EntityGraph) uniquement quand la réponse en a besoin. */
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "author_id", nullable = false)
  private Author author;

  public Book(String title, String isbn, Integer publicationYear, Author author) {
    this.title = title;
    this.isbn = isbn;
    this.publicationYear = publicationYear;
    this.author = author;
  }
}
