package com.finance.controllers;

import com.finance.models.Goal;
import com.finance.models.User;
import com.finance.repositories.GoalRepository;
import com.finance.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    @Autowired private GoalRepository goalRepo;
    @Autowired private UserRepository userRepo;

    private ResponseEntity<?> withUser(HttpServletRequest req, java.util.function.Function<User, ResponseEntity<?>> fn) {
        Long userId = AuthController.resolveUserId(req);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));
        return userRepo.findById(userId).map(fn).orElse(ResponseEntity.status(401).body(Map.of("error", "User not found")));
    }

    @GetMapping
    public ResponseEntity<?> getAll(HttpServletRequest req) {
        return withUser(req, user -> ResponseEntity.ok(goalRepo.findByUserOrderByIdDesc(user)));
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return withUser(req, user -> {
            Goal g = new Goal();
            g.setUser(user);
            g.setTitle((String) body.get("title"));
            g.setTargetAmount(((Number) body.get("targetAmount")).doubleValue());
            g.setCurrentAmount(body.get("currentAmount") != null ? ((Number) body.get("currentAmount")).doubleValue() : 0.0);
            if (body.get("deadline") != null && !body.get("deadline").toString().isEmpty())
                g.setDeadline(LocalDate.parse(body.get("deadline").toString()));
            double cur = g.getCurrentAmount();
            g.setStatus(cur >= g.getTargetAmount() ? "completed" : "active");
            return ResponseEntity.ok(goalRepo.save(g));
        });
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest req) {
        return withUser(req, user -> {
            Optional<Goal> opt = goalRepo.findById(id);
            if (opt.isEmpty() || !opt.get().getUser().getId().equals(user.getId()))
                return ResponseEntity.status(404).body(Map.of("error", "Not found"));
            Goal g = opt.get();
            if (body.get("title") != null) g.setTitle((String) body.get("title"));
            if (body.get("targetAmount") != null) g.setTargetAmount(((Number) body.get("targetAmount")).doubleValue());
            if (body.get("currentAmount") != null) g.setCurrentAmount(((Number) body.get("currentAmount")).doubleValue());
            if (body.containsKey("deadline")) {
                String dl = body.get("deadline") != null ? body.get("deadline").toString() : null;
                g.setDeadline(dl != null && !dl.isEmpty() ? LocalDate.parse(dl) : null);
            }
            g.setStatus(g.getCurrentAmount() >= g.getTargetAmount() ? "completed" : "active");
            return ResponseEntity.ok(goalRepo.save(g));
        });
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpServletRequest req) {
        return withUser(req, user -> {
            Optional<Goal> opt = goalRepo.findById(id);
            if (opt.isEmpty() || !opt.get().getUser().getId().equals(user.getId()))
                return ResponseEntity.status(404).body(Map.of("error", "Not found"));
            goalRepo.delete(opt.get());
            return ResponseEntity.ok(Map.of("success", true));
        });
    }
}
