package main.java.com.metamuse.service;

import main.java.com.metamuse.entity.Address;
import main.java.com.metamuse.entity.User;
import main.java.com.metamuse.entity.UserRole;
import main.java.com.metamuse.util.DatabaseConnection;

import java.sql.*;
import java.util.Optional;

public class UserService {
    
    public User updateProfile(User user) {
        if (getUserById(user.getIdNumber()).isEmpty()) {
            throw new RuntimeException("User not found");
        }
        
        String sql = "UPDATE user SET username = ?, email = ?, password = ?, role = ?, address_id = ? WHERE id_number = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPassword());
            stmt.setString(4, user.getRole().name());
            if (user.getAddressId() != null) {
                stmt.setLong(5, user.getAddressId());
            } else {
                stmt.setNull(5, Types.BIGINT);
            }
            stmt.setLong(6, user.getIdNumber());
            
            stmt.executeUpdate();
            return user;
        } catch (SQLException e) {
            throw new RuntimeException("Error updating user: " + e.getMessage(), e);
        }
    }
    
    public Address updateAddress(Address address) {
        String sql = "UPDATE address SET street = ?, city = ?, country = ?, postal_code = ? WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, address.getStreet());
            stmt.setString(2, address.getCity());
            stmt.setString(3, address.getCountry());
            stmt.setString(4, address.getPostalCode());
            stmt.setLong(5, address.getId());
            
            stmt.executeUpdate();
            return address;
        } catch (SQLException e) {
            throw new RuntimeException("Error updating address: " + e.getMessage(), e);
        }
    }
    
    public Optional<User> getUserById(Long id) {
        String sql = "SELECT * FROM user WHERE id_number = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, id);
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
    
    public boolean checkUsernameAvailable(String username) {
        String sql = "SELECT COUNT(*) FROM user WHERE username = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) == 0;
                }
            }
            return true;
        } catch (SQLException e) {
            throw new RuntimeException("Error checking username: " + e.getMessage(), e);
        }
    }
    
    public boolean checkEmailAvailable(String email) {
        String sql = "SELECT COUNT(*) FROM user WHERE email = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) == 0;
                }
            }
            return true;
        } catch (SQLException e) {
            throw new RuntimeException("Error checking email: " + e.getMessage(), e);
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
