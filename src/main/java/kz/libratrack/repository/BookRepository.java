package kz.libratrack.repository;

import kz.libratrack.entity.Book;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    @Override
    @EntityGraph(attributePaths = "genre")
    List<Book> findAll(Specification<Book> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = "genre")
    Optional<Book> findById(Long id);

    Optional<Book> findByIsbn(String isbn);
}
