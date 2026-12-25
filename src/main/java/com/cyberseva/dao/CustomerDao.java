package com.cyberseva.dao;

import com.cyberseva.model.Customer;
import com.cyberseva.model.UserStatus;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDao {

    public long insert(Connection conn, Customer customer) throws SQLException {
        String sql = "INSERT INTO customers (user_id, address, city, state, pincode, date_of_birth) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, customer.getUserId());
            ps.setString(2, customer.getAddress());
            ps.setString(3, customer.getCity());
            ps.setString(4, customer.getState());
            ps.setString(5, customer.getPincode());
            ps.setDate(6, customer.getDateOfBirth() != null ? Date.valueOf(customer.getDateOfBirth()) : null);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating customer profile failed, no ID returned.");
            }
        }
    }

    public Optional<Customer> findByUserId(long userId) throws SQLException {
        String sql = "SELECT c.id, c.user_id, c.address, c.city, c.state, c.pincode, c.date_of_birth, "
                + "c.created_at, c.updated_at, u.full_name, u.email, u.mobile, u.status "
                + "FROM customers c JOIN users u ON c.user_id = u.id WHERE c.user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Customer> findById(long customerId) throws SQLException {
        String sql = "SELECT c.id, c.user_id, c.address, c.city, c.state, c.pincode, c.date_of_birth, "
                + "c.created_at, c.updated_at, u.full_name, u.email, u.mobile, u.status "
                + "FROM customers c JOIN users u ON c.user_id = u.id WHERE c.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public void update(Connection conn, Customer customer) throws SQLException {
        String sql = "UPDATE customers SET address = ?, city = ?, state = ?, pincode = ?, date_of_birth = ? "
                + "WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getAddress());
            ps.setString(2, customer.getCity());
            ps.setString(3, customer.getState());
            ps.setString(4, customer.getPincode());
            ps.setDate(5, customer.getDateOfBirth() != null ? Date.valueOf(customer.getDateOfBirth()) : null);
            ps.setLong(6, customer.getUserId());
            ps.executeUpdate();
        }
    }

    public List<Customer> findAll() throws SQLException {
        String sql = "SELECT c.id, c.user_id, c.address, c.city, c.state, c.pincode, c.date_of_birth, "
                + "c.created_at, c.updated_at, u.full_name, u.email, u.mobile, u.status "
                + "FROM customers c JOIN users u ON c.user_id = u.id ORDER BY c.created_at DESC";
        List<Customer> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public long countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM customers";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setId(rs.getLong("id"));
        c.setUserId(rs.getLong("user_id"));
        c.setAddress(rs.getString("address"));
        c.setCity(rs.getString("city"));
        c.setState(rs.getString("state"));
        c.setPincode(rs.getString("pincode"));
        Date dob = rs.getDate("date_of_birth");
        c.setDateOfBirth(dob != null ? dob.toLocalDate() : null);
        Timestamp created = rs.getTimestamp("created_at");
        c.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        Timestamp updated = rs.getTimestamp("updated_at");
        c.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        c.setFullName(rs.getString("full_name"));
        c.setEmail(rs.getString("email"));
        c.setMobile(rs.getString("mobile"));
        c.setStatus(UserStatus.valueOf(rs.getString("status")));
        return c;
    }
}
