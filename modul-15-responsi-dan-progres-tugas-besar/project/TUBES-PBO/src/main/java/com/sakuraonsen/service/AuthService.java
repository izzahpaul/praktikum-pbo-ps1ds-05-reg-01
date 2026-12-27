package com.sakuraonsen.service;

import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.User;
import com.sakuraonsen.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Layanan autentikasi dan pencarian profil petugas resepsionis.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<User> authenticate(String username, String rawPassword) {
        if (username == null || rawPassword == null) {
            return Optional.empty();
        }
        return userRepository.findByUsername(username)
                .filter(user -> passwordEncoder.matches(rawPassword, user.getPasswordHash()));
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Receptionist getReceptionistByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Petugas dengan username " + username + " tidak ditemukan."));
        return user.toReceptionist()
                .orElseThrow(() -> new BusinessValidationException("Pengguna " + username + " bukan resepsionis."));
    }
}
