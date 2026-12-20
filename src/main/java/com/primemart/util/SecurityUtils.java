package com.primemart.util;

import com.primemart.entity.User;
import com.primemart.exception.ApiException;
import com.primemart.repository.UserRepository;
import com.primemart.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SecurityUtils {

    private final UserRepository userRepository;

    public SecurityUtils(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<CustomUserDetails> getCurrentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            return Optional.empty();
        }
        return Optional.of(details);
    }

    public User getCurrentUserOrThrow() {
        CustomUserDetails details = getCurrentPrincipal()
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required."));
        return userRepository.findById(details.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User session invalid."));
    }

    public Optional<User> getCurrentUserOptional() {
        return getCurrentPrincipal().flatMap(d -> userRepository.findById(d.getUserId()));
    }
}
