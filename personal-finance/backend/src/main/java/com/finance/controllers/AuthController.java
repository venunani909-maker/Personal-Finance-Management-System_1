package com.finance.controllers;

import com.finance.config.SessionStore;
import com.finance.models.User;
import com.finance.repositories.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private UserRepository userRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    /** Resolve userId from X-Session-Token header OR cookie session */
    public static Long resolveUserId(HttpServletRequest request) {
        String token = request.getHeader("X-Session-Token");
        if (token != null && !token.isBlank()) {
            Long uid = SessionStore.get(token);
            if (uid != null) return uid;
        }
        HttpSession session = request.getSession(false);
        if (session != null) return (Long) session.getAttribute("userId");
        return null;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body, HttpSession session) {
        String name = body.get("name");
        String email = body.get("email");
        String password = body.get("password");

        if (userRepo.existsByEmail(email))
            return ResponseEntity.badRequest().body(Map.of("error", "Email already registered"));

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        userRepo.save(user);

        session.setAttribute("userId", user.getId());
        SessionStore.put(session.getId(), user.getId());

        return ResponseEntity.ok(Map.of(
            "id", user.getId(), "name", user.getName(), "email", user.getEmail(),
            "sessionId", session.getId()
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body, HttpSession session) {
        String email = body.get("email");
        String password = body.get("password");

        Optional<User> opt = userRepo.findByEmail(email);
        if (opt.isEmpty() || !passwordEncoder.matches(password, opt.get().getPassword()))
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));

        User user = opt.get();
        session.setAttribute("userId", user.getId());
        SessionStore.put(session.getId(), user.getId());

        return ResponseEntity.ok(Map.of(
            "id", user.getId(), "name", user.getName(), "email", user.getEmail(),
            "sessionId", session.getId()
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        String token = request.getHeader("X-Session-Token");
        SessionStore.remove(token);
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(HttpServletRequest request) {
        Long userId = resolveUserId(request);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));
        return userRepo.findById(userId)
            .map(u -> ResponseEntity.ok(Map.of("id", u.getId(), "name", u.getName(), "email", u.getEmail())))
            .orElse(ResponseEntity.status(401).body(Map.of("error", "User not found")));
    }
}
