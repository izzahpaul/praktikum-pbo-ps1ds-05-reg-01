package com.sakuraonsen.repository;

import com.sakuraonsen.model.User;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Repository pengguna sistem (resepsionis dan peran masa depan).
 */
@Repository
public class UserRepository extends InMemoryRepository<User> {

    private final AtomicLong idGenerator = new AtomicLong(1);

    public UserRepository() {
        super(user -> String.valueOf(user.getUserId()));
    }

    @Override
    public User save(User user) {
        if (user.getUserId() == null) {
            user.setUserId(idGenerator.getAndIncrement());
        } else {
            idGenerator.updateAndGet(cur -> Math.max(cur, user.getUserId() + 1));
        }
        return super.save(user);
    }

    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String target = username.trim().toLowerCase();
        return findAll().stream()
                .filter(u -> u.getUsername().toLowerCase().equals(target))
                .findFirst();
    }
}
