package com.cyberseva.service;

import com.cyberseva.dao.CustomerDao;
import com.cyberseva.dao.UserDao;
import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ResourceNotFoundException;
import com.cyberseva.exception.ValidationException;
import com.cyberseva.model.Customer;
import com.cyberseva.security.InputValidator;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class CustomerService {
    private final CustomerDao customerDao = new CustomerDao();
    private final UserDao userDao = new UserDao();
    private final ActivityLogService logService = new ActivityLogService();

    public Customer getByUserId(long userId) {
        try {
            return customerDao.findByUserId(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load customer profile.", 500, ex);
        }
    }

    public List<Customer> listAll() {
        try {
            return customerDao.findAll();
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to list customers.", 500, ex);
        }
    }

    public void updateProfile(long userId, String actorEmail, String fullName, String mobile,
                              String address, String city, String state, String pincode, String dobRaw,
                              String ip, String userAgent) {
        String validName = InputValidator.requireNonBlank(fullName, "Full name", 120);
        String validMobile = InputValidator.requireMobile(mobile);
        String validAddress = InputValidator.optionalText(address, "Address", 255);
        String validCity = InputValidator.optionalText(city, "City", 80);
        String validState = InputValidator.optionalText(state, "State", 80);
        String validPin = pincode != null && !pincode.isBlank() ? InputValidator.requirePincode(pincode) : null;
        LocalDate dob = null;
        if (dobRaw != null && !dobRaw.isBlank()) {
            try {
                dob = LocalDate.parse(dobRaw.trim());
                if (dob.isAfter(LocalDate.now())) {
                    throw new ValidationException("Date of birth cannot be in the future.");
                }
            } catch (java.time.format.DateTimeParseException ex) {
                throw new ValidationException("Invalid date of birth format.");
            }
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Only profile fields updated; role and status are immutable here.
                userDao.updateProfile(conn, userId, validName, validMobile);

                Customer c = new Customer();
                c.setUserId(userId);
                c.setAddress(validAddress);
                c.setCity(validCity);
                c.setState(validState);
                c.setPincode(validPin);
                c.setDateOfBirth(dob);
                customerDao.update(conn, c);

                logService.log(conn, userId, actorEmail, "PROFILE_UPDATED", "CUSTOMER", userId,
                        ip, userAgent, "Customer profile updated");
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update profile.", 500, ex);
        }
    }
}
