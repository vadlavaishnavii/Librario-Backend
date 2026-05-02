package com.librario.repository;

import com.librario.entity.BorrowRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    List<BorrowRecord> findByMemberId(Long memberId);
    List<BorrowRecord> findByBookId(Long bookId);
    List<BorrowRecord> findByStatus(BorrowRecord.Status status);
    List<BorrowRecord> findByMemberIdAndStatus(Long memberId, BorrowRecord.Status status);
    List<BorrowRecord> findByMemberIdOrderByBorrowedAtDesc(Long memberId);
    long countByStatus(BorrowRecord.Status status);

    @Query("SELECT b FROM BorrowRecord b WHERE b.status = 'BORROWED' AND b.dueDate < :now")
    List<BorrowRecord> findOverdue(@Param("now") LocalDateTime now);

    @Query("SELECT b FROM BorrowRecord b WHERE b.status = 'BORROWED' AND b.dueDate = :date")
    List<BorrowRecord> findDueOn(@Param("date") LocalDateTime date);

    @Query("SELECT b FROM BorrowRecord b WHERE b.status = 'BORROWED' AND b.dueDate BETWEEN :from AND :to")
    List<BorrowRecord> findDueBetween(@Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);

    Optional<BorrowRecord> findByBookIdAndMemberIdAndStatus(
            Long bookId, Long memberId, BorrowRecord.Status status);

    @Query("SELECT b.borrowedAt, COUNT(b) FROM BorrowRecord b " +
            "WHERE b.borrowedAt >= :from GROUP BY b.borrowedAt ORDER BY b.borrowedAt")
    List<Object[]> countByDaySince(@Param("from") LocalDateTime from);
}