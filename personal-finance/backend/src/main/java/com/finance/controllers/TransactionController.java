package com.finance.controllers;

import com.finance.models.Transaction;
import com.finance.models.User;
import com.finance.repositories.TransactionRepository;
import com.finance.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    @Autowired private TransactionRepository txRepo;
    @Autowired private UserRepository userRepo;

    private ResponseEntity<?> withUser(HttpServletRequest req, java.util.function.Function<User, ResponseEntity<?>> fn) {
        Long userId = AuthController.resolveUserId(req);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));
        return userRepo.findById(userId).map(fn).orElse(ResponseEntity.status(401).body(Map.of("error", "User not found")));
    }

    @GetMapping
    public ResponseEntity<?> getAll(HttpServletRequest req) {
        return withUser(req, user -> ResponseEntity.ok(txRepo.findByUserOrderByTransactionDateDesc(user)));
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return withUser(req, user -> {
            Transaction t = new Transaction();
            t.setUser(user);
            t.setType((String) body.get("type"));
            t.setCategory((String) body.get("category"));
            t.setAmount(((Number) body.get("amount")).doubleValue());
            t.setDescription((String) body.get("description"));
            t.setTransactionDate(LocalDate.parse((String) body.get("transactionDate")));
            return ResponseEntity.ok(txRepo.save(t));
        });
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest req) {
        return withUser(req, user -> {
            Optional<Transaction> opt = txRepo.findById(id);
            if (opt.isEmpty() || !opt.get().getUser().getId().equals(user.getId()))
                return ResponseEntity.status(404).body(Map.of("error", "Not found"));
            Transaction t = opt.get();
            t.setType((String) body.get("type"));
            t.setCategory((String) body.get("category"));
            t.setAmount(((Number) body.get("amount")).doubleValue());
            t.setDescription((String) body.get("description"));
            t.setTransactionDate(LocalDate.parse((String) body.get("transactionDate")));
            return ResponseEntity.ok(txRepo.save(t));
        });
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpServletRequest req) {
        return withUser(req, user -> {
            Optional<Transaction> opt = txRepo.findById(id);
            if (opt.isEmpty() || !opt.get().getUser().getId().equals(user.getId()))
                return ResponseEntity.status(404).body(Map.of("error", "Not found"));
            txRepo.delete(opt.get());
            return ResponseEntity.ok(Map.of("success", true));
        });
    }
}
