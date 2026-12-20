package com.primemart.service;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.Customer;
import com.primemart.entity.Role;
import com.primemart.entity.User;
import com.primemart.exception.ApiException;
import com.primemart.repository.CustomerRepository;
import com.primemart.repository.RoleRepository;
import com.primemart.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.auditService = auditService;
    }

    @Transactional
    public UserInfoResponse registerCustomer(RegisterRequest req, HttpServletRequest httpRequest) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseGet(() -> roleRepository.save(new Role("CUSTOMER", "Customer shopping access")));

        User user = new User();
        user.setEmail(email);
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone() != null ? req.phone().trim() : null);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setActive(true);
        user.getRoles().add(customerRole);
        user = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setLoyaltyPoints(0);
        customer.setAddress(req.address());
        customer.setCity(req.city());
        customer.setPincode(req.pincode());
        customerRepository.save(customer);

        authenticateIntoSession(email, req.password(), httpRequest);
        auditService.log(user, "CUSTOMER_REGISTERED", "USER", user.getId(), "New customer registered: " + email);
        return toUserInfo(user);
    }

    public boolean isAdminSetupRequired() {
        return userRepository.countByRoleName("ADMIN") == 0;
    }

    @Transactional
    public UserInfoResponse setupInitialAdmin(AdminSetupRequest req, HttpServletRequest httpRequest) {
        if (userRepository.countByRoleName("ADMIN") > 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Initial Admin setup is already completed. Please use Admin Login.");
        }
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseGet(() -> roleRepository.save(new Role("ADMIN", "Full supermarket administration access")));

        User admin = new User();
        admin.setEmail(email);
        admin.setFullName(req.fullName().trim());
        admin.setPhone(req.phone() != null ? req.phone().trim() : null);
        admin.setPasswordHash(passwordEncoder.encode(req.password()));
        admin.setActive(true);
        admin.getRoles().add(adminRole);
        admin = userRepository.save(admin);

        authenticateIntoSession(email, req.password(), httpRequest);
        auditService.log(admin, "INITIAL_ADMIN_SETUP", "USER", admin.getId(),
                "Initial administrator account configured: " + email);
        return toUserInfo(admin);
    }

    public UserInfoResponse login(LoginRequest req, HttpServletRequest httpRequest) {
        String email = req.email().trim().toLowerCase();
        authenticateIntoSession(email, req.password(), httpRequest);
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        auditService.log(user, "USER_LOGIN", "USER", user.getId(), "User logged in: " + email);
        return toUserInfo(user);
    }

    public void logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public UserInfoResponse toUserInfo(User user) {
        Set<String> roles = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        Customer customer = customerRepository.findByUserId(user.getId()).orElse(null);
        return new UserInfoResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                roles,
                user.getActive(),
                customer != null ? customer.getId() : null,
                customer != null ? customer.getLoyaltyPoints() : 0,
                customer != null ? customer.getAddress() : null,
                customer != null ? customer.getCity() : null,
                customer != null ? customer.getPincode() : null
        );
    }

    @Transactional
    public UserInfoResponse updateProfile(User user, ProfileUpdateRequest req) {
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone());
        userRepository.save(user);

        Customer customer = customerRepository.findByUserId(user.getId()).orElse(null);
        if (customer != null) {
            customer.setAddress(req.address());
            customer.setCity(req.city());
            customer.setPincode(req.pincode());
            customerRepository.save(customer);
        }
        auditService.log(user, "PROFILE_UPDATED", "USER", user.getId(), "Updated profile details");
        return toUserInfo(user);
    }

    private void authenticateIntoSession(String email, String password, HttpServletRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }
}
