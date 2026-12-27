package com.sakuraonsen.web;

import com.sakuraonsen.model.User;
import com.sakuraonsen.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Menyediakan data petugas aktif dan konteks navigasi ke seluruh halaman Thymeleaf.
 */
@ControllerAdvice
public class CurrentUserAdvice {

    private final AuthService authService;
    private final String hotelName;

    public CurrentUserAdvice(AuthService authService,
                             @Value("${sakura.hotel.name:Sakura Onsen Ryokan & Hotel}") String hotelName) {
        this.authService = authService;
        this.hotelName = hotelName;
    }

    @ModelAttribute("hotelName")
    public String hotelName() {
        return hotelName;
    }

    @ModelAttribute("currentStaffName")
    public String currentStaffName(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "";
        }
        return authService.findByUsername(authentication.getName())
                .map(User::getFullName)
                .orElse(authentication.getName());
    }

    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return request != null ? request.getRequestURI() : "";
    }
}
