package com.finance.controllers;

import com.finance.models.Budget;
import com.finance.models.User;
import com.finance.repositories.BudgetRepository;
import com.finance.repositories.TransactionRepository;
import com.finance.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    @Autowired private BudgetRepository budgetRepo;
    @Autowired private TransactionRepository txRepo;
    @Autowired private UserRepository userRepo;

    private ResponseEntity<?> withUser(HttpServletRequest req, java.util.function.Function<User, ResponseEntity<?>> fn) {
        Long userId = AuthController.resolveUserId(req);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));
        return userRepo.findById(userId).map(fn).orElse(ResponseEntity.status(401).body(Map.of("error", "User not found")));
    }

    @GetMapping
    public ResponseEntity<?> getAll(@RequestParam(defaultValue = "0") int month,
                                    @RequestParam(defaultValue = "0") int year,
                                    HttpServletRequest req) {
        return withUser(req, user -> {
            int m = month == 0 ? LocalDate.now().getMonthValue() : month;
            int y = year == 0 ? LocalDate.now().getYear() : year;
            List<Budget> budgets = budgetRepo.findByUserAndMonthAndYear(user, m, y);
            List<Map<String, Object>> result = new ArrayList<>();
            for (Budget b : budgets) {
                double spent = txRepo.spentByCategory(user, b.getCategory(), m, y);
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", b.getId());
                row.put("category", b.getCategory());
                row.put("amount", b.getAmount());
                row.put("month", b.getMonth());
                row.put("year", b.getYear());
                row.put("spent", spent);
                result.add(row);
            }
            return ResponseEntity.ok(result);
        });
    }

    @PostMapping
    public ResponseEntity<?> save(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return withUser(req, user -> {
            String category = (String) body.get("category");
            double amount = ((Number) body.get("amount")).doubleValue();
            int month = ((Number) body.get("month")).intValue();
            int year = ((Number) body.get("year")).intValue();
            Budget budget = budgetRepo.findByUserAndCategoryAndMonthAndYear(user, category, month, year)
                .orElse(new Budget());
            budget.setUser(user);
            budget.setCategory(category);
            budget.setAmount(amount);
            budget.setMonth(month);
            budget.setYear(year);
            return ResponseEntity.ok(budgetRepo.save(budget));
        });
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest req) {
        return withUser(req, user -> {
            Optional<Budget> opt = budgetRepo.findById(id);
            if (opt.isEmpty() || !opt.get().getUser().getId().equals(user.getId()))
                return ResponseEntity.status(404).body(Map.of("error", "Not found"));
            Budget budget = opt.get();
            budget.setAmount(((Number) body.get("amount")).doubleValue());
            return ResponseEntity.ok(budgetRepo.save(budget));
        });
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpServletRequest req) {
        return withUser(req, user -> {
            Optional<Budget> opt = budgetRepo.findById(id);
            if (opt.isEmpty() || !opt.get().getUser().getId().equals(user.getId()))
                return ResponseEntity.status(404).body(Map.of("error", "Not found"));
            budgetRepo.delete(opt.get());
            return ResponseEntity.ok(Map.of("success", true));
        });
    }
}
