package com.cyberseva.service;

import com.cyberseva.dao.AdminDao;
import com.cyberseva.dao.CustomerDao;
import com.cyberseva.dao.CyberCafeDao;
import com.cyberseva.dao.UserDao;
import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ValidationException;
import com.cyberseva.model.Admin;
import com.cyberseva.model.ApprovalStatus;
import com.cyberseva.model.Customer;
import com.cyberseva.model.CyberCafe;
import com.cyberseva.model.Role;
import com.cyberseva.model.User;
import com.cyberseva.model.UserStatus;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.LoginAttemptService;
import com.cyberseva.security.PasswordUtil;
import com.cyberseva.util.AppConfig;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Handles authentication, registration (Customer & Cyber Cafe Owner),
 * lockout/rate limiting, and prevents user enumeration and self-role escalation.
 */
public class AuthService {
    private static final String GENERIC_LOGIN_ERROR = "Invalid email or password.";

    private final UserDao userDao = new UserDao();
    private final CustomerDao customerDao = new CustomerDao();
    private final AdminDao adminDao = new AdminDao();
    private final CyberCafeDao cafeDao = new CyberCafeDao();
    private final ActivityLogService logService = new ActivityLogService();

    public record AuthResult(User user, Long profileId) {
    }

    public AuthResult authenticate(String rawEmail, String password, Role expectedRole, String ip, String userAgent) {
        if (LoginAttemptService.isIpBlocked(ip)) {
            logService.log(null, rawEmail, "LOGIN_IP_BLOCKED", "USER", null, ip, userAgent,
                    "Blocked login attempt due to excessive IP failures");
            throw new CyberSevaException("Too many failed login attempts. Please try again later.", 429);
        }

        if (rawEmail == null || rawEmail.isBlank() || password == null || password.isEmpty()) {
            throw new ValidationException(GENERIC_LOGIN_ERROR);
        }

        String email;
        try {
            email = InputValidator.normalizeEmail(rawEmail);
        } catch (ValidationException ex) {
            LoginAttemptService.recordIpFailure(ip);
            throw new ValidationException(GENERIC_LOGIN_ERROR);
        }

        try {
            Optional<User> optUser = userDao.findByEmail(email);
            if (optUser.isEmpty()) {
                // Perform dummy hash comparison to reduce timing-based user enumeration
                PasswordUtil.verifyPassword(password, "$2a$12$C6UzMDM.H6dfI/f/IKcEeO9N2nK9/8wV2k6R.1N9c2z9E8w8lR3sO");
                LoginAttemptService.recordIpFailure(ip);
                logService.log(null, email, "LOGIN_FAILED", "USER", null, ip, userAgent, "Unknown email");
                throw new CyberSevaException(GENERIC_LOGIN_ERROR, 401);
            }

            User user = optUser.get();

            // Account lockout check
            if (user.getLockUntil() != null && user.getLockUntil().isAfter(LocalDateTime.now())) {
                logService.log(user.getId(), email, "LOGIN_LOCKED", "USER", user.getId(), ip, userAgent,
                        "Login attempted during lockout window");
                throw new CyberSevaException("Account is temporarily locked due to multiple failed attempts. Please try again later.", 429);
            }

            boolean passwordMatch = PasswordUtil.verifyPassword(password, user.getPasswordHash());
            if (!passwordMatch || (expectedRole != null && user.getRole() != expectedRole)) {
                int attempts = user.getFailedLoginAttempts() + 1;
                LocalDateTime lockUntil = attempts >= AppConfig.getMaxLoginAttempts()
                        ? LocalDateTime.now().plusMinutes(AppConfig.getLoginLockMinutes())
                        : null;
                userDao.updateLoginFailure(user.getId(), attempts, lockUntil);
                LoginAttemptService.recordIpFailure(ip);
                logService.log(user.getId(), email, "LOGIN_FAILED", "USER", user.getId(), ip, userAgent,
                        lockUntil != null ? "Account locked after failed attempts" : "Bad credentials or wrong portal");
                throw new CyberSevaException(GENERIC_LOGIN_ERROR, 401);
            }

            // Reset failure counters on valid password
            userDao.resetLoginFailures(user.getId());
            LoginAttemptService.clearIp(ip);

            if (user.getStatus() == UserStatus.PENDING) {
                throw new CyberSevaException("Your cyber café registration is pending admin approval.", 403);
            }
            if (user.getStatus() == UserStatus.REJECTED) {
                throw new CyberSevaException("Your registration was rejected by the administrator.", 403);
            }
            if (user.getStatus() == UserStatus.SUSPENDED) {
                throw new CyberSevaException("Your account has been suspended. Please contact support.", 403);
            }

            Long profileId = resolveProfileId(user);
            logService.log(user.getId(), user.getEmail(), "LOGIN_SUCCESS", "USER", user.getId(), ip, userAgent,
                    "Role=" + user.getRole());
            return new AuthResult(user, profileId);
        } catch (SQLException ex) {
            throw new CyberSevaException("Authentication service is temporarily unavailable.", 500, ex);
        }
    }

    public long registerCustomer(String fullName, String email, String mobile, String password, String confirmPassword,
                                 String address, String city, String state, String pincode, String dobRaw,
                                 String ip, String userAgent) {
        String validName = InputValidator.requireNonBlank(fullName, "Full name", 120);
        String validEmail = InputValidator.normalizeEmail(email);
        String validMobile = InputValidator.requireMobile(mobile);
        validatePasswordPair(password, confirmPassword);
        String validAddress = InputValidator.optionalText(address, "Address", 255);
        String validCity = InputValidator.optionalText(city, "City", 80);
        String validState = InputValidator.optionalText(state, "State", 80);
        String validPincode = pincode != null && !pincode.isBlank() ? InputValidator.requirePincode(pincode) : null;
        LocalDate dob = parseOptionalDate(dobRaw);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (userDao.emailExists(conn, validEmail)) {
                    throw new ValidationException("An account with this email already exists.");
                }

                // Role is HARDCODED to CUSTOMER server-side; client parameters can never set role.
                User user = new User();
                user.setEmail(validEmail);
                user.setPasswordHash(PasswordUtil.hashPassword(password));
                user.setFullName(validName);
                user.setMobile(validMobile);
                user.setRole(Role.CUSTOMER);
                user.setStatus(UserStatus.ACTIVE);
                long userId = userDao.insert(conn, user);

                Customer customer = new Customer();
                customer.setUserId(userId);
                customer.setAddress(validAddress);
                customer.setCity(validCity);
                customer.setState(validState);
                customer.setPincode(validPincode);
                customer.setDateOfBirth(dob);
                long customerId = customerDao.insert(conn, customer);

                logService.log(conn, userId, validEmail, "CUSTOMER_REGISTERED", "CUSTOMER", customerId,
                        ip, userAgent, "New customer account created");
                conn.commit();
                return customerId;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Unable to complete registration at this time.", 500, ex);
        }
    }

    public long registerCafeOwner(String ownerName, String cafeName, String email, String mobile,
                                  String password, String confirmPassword,
                                  String businessAddress, String city, String pincode,
                                  String availableServices, String verificationInfo, String licenseNumber,
                                  String ip, String userAgent) {
        String validOwner = InputValidator.requireNonBlank(ownerName, "Owner name", 120);
        String validCafe = InputValidator.requireNonBlank(cafeName, "Cyber café name", 150);
        String validEmail = InputValidator.normalizeEmail(email);
        String validMobile = InputValidator.requireMobile(mobile);
        validatePasswordPair(password, confirmPassword);
        String validAddress = InputValidator.requireNonBlank(businessAddress, "Business address", 255);
        String validCity = InputValidator.requireNonBlank(city, "City", 80);
        String validPincode = InputValidator.requirePincode(pincode);
        String validServices = InputValidator.requireNonBlank(availableServices, "Available services", 500);
        String validVerification = InputValidator.requireNonBlank(verificationInfo, "Business verification information", 500);
        String validLicense = InputValidator.optionalText(licenseNumber, "License / registration number", 80);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (userDao.emailExists(conn, validEmail)) {
                    throw new ValidationException("An account with this email already exists.");
                }

                // Role is HARDCODED to CAFE_OWNER and status to PENDING server-side.
                User user = new User();
                user.setEmail(validEmail);
                user.setPasswordHash(PasswordUtil.hashPassword(password));
                user.setFullName(validOwner);
                user.setMobile(validMobile);
                user.setRole(Role.CAFE_OWNER);
                user.setStatus(UserStatus.PENDING);
                long userId = userDao.insert(conn, user);

                CyberCafe cafe = new CyberCafe();
                cafe.setOwnerUserId(userId);
                cafe.setCafeName(validCafe);
                cafe.setBusinessAddress(validAddress);
                cafe.setCity(validCity);
                cafe.setPincode(validPincode);
                cafe.setAvailableServices(validServices);
                cafe.setVerificationInfo(validVerification);
                cafe.setLicenseNumber(validLicense);
                long cafeId = cafeDao.insert(conn, cafe);

                logService.log(conn, userId, validEmail, "CAFE_REGISTERED", "CYBER_CAFE", cafeId,
                        ip, userAgent, "New cyber café registration submitted (PENDING approval)");
                conn.commit();
                return cafeId;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Unable to submit cyber café registration.", 500, ex);
        }
    }

    private Long resolveProfileId(User user) throws SQLException {
        return switch (user.getRole()) {
            case CUSTOMER -> customerDao.findByUserId(user.getId()).map(Customer::getId).orElse(null);
            case ADMIN -> adminDao.findByUserId(user.getId()).map(Admin::getId).orElse(null);
            case CAFE_OWNER -> {
                CyberCafe cafe = cafeDao.findByOwnerUserId(user.getId())
                        .orElseThrow(() -> new CyberSevaException("Cyber café profile not found.", 403));
                if (cafe.getApprovalStatus() != ApprovalStatus.APPROVED) {
                    throw new CyberSevaException("Your cyber café is not approved to access the dashboard.", 403);
                }
                yield cafe.getId();
            }
        };
    }

    private void validatePasswordPair(String password, String confirmPassword) {
        if (password == null || !password.equals(confirmPassword)) {
            throw new ValidationException("Password and confirmation password do not match.");
        }
        if (!PasswordUtil.isStrongPassword(password)) {
            throw new ValidationException(
                    "Password must be 8–72 characters and include uppercase, lowercase, a digit, and a special character.");
        }
    }

    private LocalDate parseOptionalDate(String dobRaw) {
        String cleaned = InputValidator.trimOrNull(dobRaw);
        if (cleaned == null) {
            return null;
        }
        try {
            LocalDate d = LocalDate.parse(cleaned);
            if (d.isAfter(LocalDate.now()) || d.isBefore(LocalDate.of(1900, 1, 1))) {
                throw new ValidationException("Please enter a valid date of birth.");
            }
            return d;
        } catch (java.time.format.DateTimeParseException ex) {
            throw new ValidationException("Invalid date format for date of birth (use YYYY-MM-DD).");
        }
    }
}
