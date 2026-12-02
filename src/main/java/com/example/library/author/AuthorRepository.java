package com.example.library.author;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuthorRepository
    extends JpaRepository<Author, UUID>, JpaSpecificationExecutor<Author> {}
