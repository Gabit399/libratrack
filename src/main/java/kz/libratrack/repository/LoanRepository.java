package kz.libratrack.repository;

import kz.libratrack.entity.Loan;
import kz.libratrack.entity.LoanStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    @Override
    @EntityGraph(attributePaths = {"book", "user"})
    Optional<Loan> findById(Long id);

    @EntityGraph(attributePaths = {"book", "user"})
    List<Loan> findByUserIdOrderByReservedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"book", "user"})
    List<Loan> findByStatusOrderByReservedAt(LoanStatus status);

    @EntityGraph(attributePaths = {"book", "user"})
    List<Loan> findByStatusInOrderByDueDate(Collection<LoanStatus> statuses);

    @EntityGraph(attributePaths = {"book", "user"})
    List<Loan> findByStatusAndReservedAtBefore(LoanStatus status, LocalDateTime moment);

    List<Loan> findByStatusAndDueDateBefore(LoanStatus status, LocalDate date);

    long countByStatus(LoanStatus status);

    long countByStatusIn(Collection<LoanStatus> statuses);

    long countByUserIdAndStatusIn(Long userId, Collection<LoanStatus> statuses);

    boolean existsByUserIdAndBookIdAndStatusIn(Long userId, Long bookId, Collection<LoanStatus> statuses);

    boolean existsByBookId(Long bookId);
}
