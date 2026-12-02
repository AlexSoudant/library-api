package com.example.library.book;

import com.example.library.author.Author;
import com.example.library.author.AuthorRepository;
import com.example.library.common.error.ReferencedResourceNotFoundException;
import com.example.library.common.error.ResourceNotFoundException;
import com.example.library.common.error.VersionMismatchException;
import com.example.library.common.web.JsonMergePatcher;
import com.example.library.common.web.Versioned;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

  private final BookRepository bookRepository;
  private final AuthorRepository authorRepository;
  private final JsonMergePatcher mergePatcher;

  public Page<BookResponse> search(BookFilter filter, Pageable pageable) {
    return bookRepository
        .findAll(BookSpecifications.matching(filter), pageable)
        .map(BookMapper::toResponse);
  }

  /** Vue imbriquée /authors/{id}/books : 404 si l'auteur n'existe pas, plutôt qu'une page vide. */
  public Page<BookResponse> findByAuthor(UUID authorId, Pageable pageable) {
    if (!authorRepository.existsById(authorId)) {
      throw new ResourceNotFoundException("Author", authorId);
    }
    return search(BookFilter.byAuthor(authorId), pageable);
  }

  public Versioned<BookResponse> get(UUID id) {
    return BookMapper.toVersioned(findBook(id));
  }

  @Transactional
  public Versioned<BookResponse> create(BookRequest request) {
    ensureIsbnIsFree(request.isbn());
    Author author = findReferencedAuthor(request.authorId());
    Book book =
        bookRepository.saveAndFlush(
            new Book(request.title(), request.isbn(), request.publicationYear(), author));
    log.info("Book {} created", book.getId());
    return BookMapper.toVersioned(book);
  }

  @Transactional
  public Versioned<BookResponse> replace(
      UUID id, BookRequest request, Optional<Long> expectedVersion) {
    Book book = findBook(id);
    VersionMismatchException.check(expectedVersion, book.getVersion());
    apply(request, book);
    // flush : la nouvelle version (et donc l'ETag renvoyé) n'est connue qu'après l'UPDATE.
    bookRepository.flush();
    return BookMapper.toVersioned(book);
  }

  @Transactional
  public Versioned<BookResponse> patch(UUID id, JsonNode patch, Optional<Long> expectedVersion) {
    Book book = findBook(id);
    VersionMismatchException.check(expectedVersion, book.getVersion());
    apply(mergePatcher.apply(BookMapper.toRequest(book), patch, BookRequest.class), book);
    bookRepository.flush();
    return BookMapper.toVersioned(book);
  }

  @Transactional
  public void delete(UUID id, Optional<Long> expectedVersion) {
    Book book = findBook(id);
    VersionMismatchException.check(expectedVersion, book.getVersion());
    bookRepository.delete(book);
    log.info("Book {} deleted", id);
  }

  private void apply(BookRequest request, Book book) {
    if (!request.isbn().equals(book.getIsbn())) {
      ensureIsbnIsFree(request.isbn());
    }
    if (!request.authorId().equals(book.getAuthor().getId())) {
      book.setAuthor(findReferencedAuthor(request.authorId()));
    }
    book.setTitle(request.title());
    book.setIsbn(request.isbn());
    book.setPublicationYear(request.publicationYear());
  }

  private void ensureIsbnIsFree(String isbn) {
    if (bookRepository.existsByIsbn(isbn)) {
      throw new IsbnAlreadyExistsException(isbn);
    }
  }

  private Book findBook(UUID id) {
    return bookRepository
        .findWithAuthorById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Book", id));
  }

  private Author findReferencedAuthor(UUID authorId) {
    return authorRepository
        .findById(authorId)
        .orElseThrow(() -> new ReferencedResourceNotFoundException("authorId", "Author", authorId));
  }
}
