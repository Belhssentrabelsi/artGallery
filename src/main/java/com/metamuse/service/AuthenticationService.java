package main.java.com.metamuse.service;

import main.java.com.metamuse.entity.Address;
import main.java.com.metamuse.entity.User;
import main.java.com.metamuse.entity.UserRole;
import main.java.com.metamuse.util.DatabaseConnection;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.util.Optional;

public class AuthenticationService {
    
    private User currentUser;
    
    public AuthenticationService() {
        this.currentUser = null;
    }
    
    public User register(String username, String email, String password, UserRole role, Address address) {
        if (!isValidEmail(email)) {
            throw new RuntimeException("Invalid email format");
        }
        
        String passwordError = validatePasswordStrength(password);
        if (passwordError != null) {
            throw new RuntimeException(passwordError);
        }
        
        if (findUserByUsername(username).isPresent()) {
            throw new RuntimeException("Username already exists");
        }
        
        if (findUserByEmail(email).isPresent()) {
            throw new RuntimeException("Email already exists");
        }
        
        Long addressId = null;
        if (address != null) {
            addressId = createAddress(address);
        }
        
        String hashedPassword = hashPassword(password);
        
        String sql = "INSERT INTO user (username, email, password, role, address_id) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, username);
            stmt.setString(2, email);
            stmt.setString(3, hashedPassword);
            stmt.setString(4, role.name());
            if (addressId != null) {
                stmt.setLong(5, addressId);
            } else {
                stmt.setNull(5, Types.BIGINT);
            }
            
            stmt.executeUpdate();
            
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    User user = new User();
                    user.setIdNumber(rs.getLong(1));
                    user.setUsername(username);
                    user.setEmail(email);
                    user.setPassword(hashedPassword);
                    user.setRole(role);
                    user.setAddressId(addressId);
                    
                    sendConfirmationEmail(email, username);
                    
                    return user;
                }
            }
            throw new RuntimeException("Failed to create user");
        } catch (SQLException e) {
            throw new RuntimeException("Error creating user: " + e.getMessage(), e);
        }
    }
    
    public boolean requestPasswordReset(String email) {
        Optional<User> userOpt = findUserByEmail(email);
        
        if (userOpt.isEmpty()) {
            return false;
        }
        
        User user = userOpt.get();
        String resetToken = generateResetToken();
        
        sendPasswordResetEmail(email, user.getUsername(), resetToken);
        
        return true;
    }
    
    public boolean resetPassword(String email, String resetToken, String newPassword) {
        String passwordError = validatePasswordStrength(newPassword);
        if (passwordError != null) {
            throw new RuntimeException(passwordError);
        }
        
        Optional<User> userOpt = findUserByEmail(email);
        
        if (userOpt.isEmpty()) {
            return false;
        }
        
        User user = userOpt.get();
        String hashedPassword = hashPassword(newPassword);
        
        String sql = "UPDATE user SET password = ? WHERE id_number = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, hashedPassword);
            stmt.setLong(2, user.getIdNumber());
            stmt.executeUpdate();
            
            return true;
        } catch (SQLException e) {
            throw new RuntimeException("Error resetting password: " + e.getMessage(), e);
        }
    }
    
    private boolean isValidEmail(String email) {
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return email != null && email.matches(emailRegex);
    }
    
    private String validatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            return "Password must be at least 8 characters long";
        }
        
        if (password.length() > 128) {
            return "Password must not exceed 128 characters";
        }
        
        boolean hasUpperCase = false;
        boolean hasLowerCase = false;
        boolean hasDigit = false;
        boolean hasSpecialChar = false;
        
        String specialChars = "!@#$%^&*()_+-=[]{}|;:,.<>?";
        
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUpperCase = true;
            } else if (Character.isLowerCase(c)) {
                hasLowerCase = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (specialChars.indexOf(c) >= 0) {
                hasSpecialChar = true;
            }
        }
        
        if (!hasUpperCase) {
            return "Password must contain at least one uppercase letter";
        }
        
        if (!hasLowerCase) {
            return "Password must contain at least one lowercase letter";
        }
        
        if (!hasDigit) {
            return "Password must contain at least one digit";
        }
        
        if (!hasSpecialChar) {
            return "Password must contain at least one special character (!@#$%^&*()_+-=[]{}|;:,.<>?)";
        }
        
        return null;
    }
    
    private String generateResetToken() {
        return java.util.UUID.randomUUID().toString();
    }
    
    private void sendConfirmationEmail(String email, String username) {
        System.out.println("Sending confirmation email to: " + email);
        System.out.println("Welcome " + username + "! Your registration was successful.");
    }
    
    private void sendPasswordResetEmail(String email, String username, String resetToken) {
        System.out.println("Sending password reset email to: " + email);
        System.out.println("Reset token for " + username + ": " + resetToken);
    }
    
    public Optional<User> login(String username, String password) {
        Optional<User> userOpt = findUserByUsername(username);
        
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (verifyPassword(password, user.getPassword())) {
                currentUser = user;
                return Optional.of(user);
            }
        }
        
        return Optional.empty();
    }
    
    public void logout() {
        currentUser = null;
    }
    
    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }
    
    public String hashPassword(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }
    
    public boolean verifyPassword(String password, String hashedPassword) {
        return BCrypt.checkpw(password, hashedPassword);
    }
    
    private Optional<User> findUserByUsername(String username) {
        String sql = "SELECT * FROM user WHERE username = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapToUser(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error finding user: " + e.getMessage(), e);
        }
    }
    
    private Optional<User> findUserByEmail(String email) {
        String sql = "SELECT * FROM user WHERE email = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapToUser(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error finding user: " + e.getMessage(), e);
        }
    }
    
    private Long createAddress(Address address) {
        String sql = "INSERT INTO address (street, city, country, postal_code) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, address.getStreet());
            stmt.setString(2, address.getCity());
            stmt.setString(3, address.getCountry());
            stmt.setString(4, address.getPostalCode());
            stmt.executeUpdate();
            
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
            throw new RuntimeException("Failed to create address");
        } catch (SQLException e) {
            throw new RuntimeException("Error creating address: " + e.getMessage(), e);
        }
    }
    
    private User mapToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setIdNumber(rs.getLong("id_number"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        user.setRole(UserRole.valueOf(rs.getString("role")));
        
        Long addressId = rs.getLong("address_id");
        if (!rs.wasNull()) {
            user.setAddressId(addressId);
        }
        
        return user;
    }
}
