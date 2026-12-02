package com.example.library.author;

import com.example.library.book.BookRepository;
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
public class AuthorService {

  private final AuthorRepository authorRepository;
  private final BookRepository bookRepository;
  private final JsonMergePatcher mergePatcher;

  public Page<AuthorResponse> search(AuthorFilter filter, Pageable pageable) {
    return authorRepository
        .findAll(AuthorSpecifications.matching(filter), pageable)
        .map(AuthorMapper::toResponse);
  }

  public Versioned<AuthorResponse> get(UUID id) {
    return AuthorMapper.toVersioned(findAuthor(id));
  }

  @Transactional
  public Versioned<AuthorResponse> create(AuthorRequest request) {
    Author author =
        authorRepository.saveAndFlush(
            new Author(request.firstName(), request.lastName(), request.birthDate()));
    log.info("Author {} created", author.getId());
    return AuthorMapper.toVersioned(author);
  }

  @Transactional
  public Versioned<AuthorResponse> replace(
      UUID id, AuthorRequest request, Optional<Long> expectedVersion) {
    Author author = findAuthor(id);
    VersionMismatchException.check(expectedVersion, author.getVersion());
    AuthorMapper.apply(request, author);
    // flush : la nouvelle version (et donc l'ETag renvoyé) n'est connue qu'après l'UPDATE.
    authorRepository.flush();
    return AuthorMapper.toVersioned(author);
  }

  @Transactional
  public Versioned<AuthorResponse> patch(UUID id, JsonNode patch, Optional<Long> expectedVersion) {
    Author author = findAuthor(id);
    VersionMismatchException.check(expectedVersion, author.getVersion());
    AuthorRequest patched =
        mergePatcher.apply(AuthorMapper.toRequest(author), patch, AuthorRequest.class);
    AuthorMapper.apply(patched, author);
    authorRepository.flush();
    return AuthorMapper.toVersioned(author);
  }

  @Transactional
  public void delete(UUID id, Optional<Long> expectedVersion) {
    Author author = findAuthor(id);
    VersionMismatchException.check(expectedVersion, author.getVersion());
    long bookCount = bookRepository.countByAuthorId(id);
    if (bookCount > 0) {
      throw new AuthorHasBooksException(id, bookCount);
    }
    authorRepository.delete(author);
    log.info("Author {} deleted", id);
  }

  private Author findAuthor(UUID id) {
    return authorRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Author", id));
  }
}
