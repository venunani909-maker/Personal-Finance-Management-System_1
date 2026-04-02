package com.finance.controllers;

import com.finance.models.User;
import com.finance.repositories.TransactionRepository;
import com.finance.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired private TransactionRepository txRepo;
    @Autowired private UserRepository userRepo;

    @GetMapping
    public ResponseEntity<?> getDashboard(HttpServletRequest request) {
        Long userId = AuthController.resolveUserId(request);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));

        Optional<User> opt = userRepo.findById(userId);
        if (opt.isEmpty()) return ResponseEntity.status(401).body(Map.of("error", "User not found"));
        User user = opt.get();

        int month = LocalDate.now().getMonthValue();
        int year = LocalDate.now().getYear();

        double income = txRepo.sumByUserAndTypeAndMonth(user, "income", month, year);
        double expense = txRepo.sumByUserAndTypeAndMonth(user, "expense", month, year);

        Map<String, Double> byCategory = new LinkedHashMap<>();
        for (Object[] row : txRepo.expenseByCategory(user, month, year))
            byCategory.put((String) row[0], ((Number) row[1]).doubleValue());

        LocalDate sixMonthsAgo = LocalDate.now().minusMonths(6).withDayOfMonth(1);
        Map<String, Map<String, Double>> trend = new LinkedHashMap<>();
        for (Object[] row : txRepo.rawTransactionsSince(user, sixMonthsAgo)) {
            LocalDate date = (LocalDate) row[0];
            String type = (String) row[1];
            double amount = ((Number) row[2]).doubleValue();
            String monthKey = String.format("%d-%02d", date.getYear(), date.getMonthValue());
            trend.computeIfAbsent(monthKey, k -> new LinkedHashMap<>()).merge(type, amount, Double::sum);
        }

        List<Map<String, Object>> recent = new ArrayList<>();
        for (var t : txRepo.findTop5ByUserOrderByTransactionDateDesc(user)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", t.getId());
            row.put("type", t.getType());
            row.put("category", t.getCategory());
            row.put("amount", t.getAmount());
            row.put("description", t.getDescription());
            row.put("transactionDate", t.getTransactionDate().toString());
            recent.add(row);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("monthlyIncome", income);
        data.put("monthlyExpense", expense);
        data.put("balance", income - expense);
        data.put("expenseByCategory", byCategory);
        data.put("monthlyTrend", trend);
        data.put("recentTransactions", recent);
        return ResponseEntity.ok(data);
    }
}
