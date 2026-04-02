package com.finance.repositories;

import com.finance.models.Transaction;
import com.finance.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Map;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByUserOrderByTransactionDateDesc(User user);

    List<Transaction> findTop5ByUserOrderByTransactionDateDesc(User user);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.user = :user AND t.type = :type AND MONTH(t.transactionDate) = :month AND YEAR(t.transactionDate) = :year")
    Double sumByUserAndTypeAndMonth(@Param("user") User user, @Param("type") String type, @Param("month") int month, @Param("year") int year);

    @Query("SELECT t.category, SUM(t.amount) FROM Transaction t WHERE t.user = :user AND t.type = 'expense' AND MONTH(t.transactionDate) = :month AND YEAR(t.transactionDate) = :year GROUP BY t.category")
    List<Object[]> expenseByCategory(@Param("user") User user, @Param("month") int month, @Param("year") int year);

    @Query("SELECT t.transactionDate, t.type, t.amount FROM Transaction t WHERE t.user = :user AND t.transactionDate >= :fromDate ORDER BY t.transactionDate")
    List<Object[]> rawTransactionsSince(@Param("user") User user, @Param("fromDate") java.time.LocalDate fromDate);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.user = :user AND t.type = 'expense' AND t.category = :category AND MONTH(t.transactionDate) = :month AND YEAR(t.transactionDate) = :year")
    Double spentByCategory(@Param("user") User user, @Param("category") String category, @Param("month") int month, @Param("year") int year);
}
