package com.finance.config;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory token → userId store.
 * Used so the frontend can send X-Session-Token header instead of relying on cookies,
 * which are blocked cross-origin in browsers.
 */
@Component
public class SessionStore {

    private static final ConcurrentHashMap<String, Long> store = new ConcurrentHashMap<>();

    public static void put(String token, Long userId) {
        store.put(token, userId);
    }

    public static Long get(String token) {
        if (token == null) return null;
        return store.get(token);
    }

    public static void remove(String token) {
        if (token != null) store.remove(token);
    }
}
