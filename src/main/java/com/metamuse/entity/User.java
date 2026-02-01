package main.java.com.metamuse.entity;

/**
 * Entity class representing a user in the Art Gallery Management System.
 * Users can have different roles (ADMIN, ARTIST, VISITOR) which determine their permissions.
 */
public class User {
    private Long idNumber;
    private String username;
    private String email;
    private String password;
    private UserRole role;
    private Long addressId;
     // Loaded via join, can be null if not loaded
    private Address address;
    
    // Default constructor
    public User() {
    }
    
    // Constructor with all fields except address (for creation without join)
    public User(Long idNumber, String username, String email, String password, UserRole role, Long addressId) {
        this.idNumber = idNumber;
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.addressId = addressId;
    }
    
    // Constructor with all fields including address (for retrieval with join)
    public User(Long idNumber, String username, String email, String password, UserRole role, Long addressId, Address address) {
        this.idNumber = idNumber;
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.addressId = addressId;
        this.address = address;
    }
    
    // Getters and Setters
    
    public Long getIdNumber() {
        return idNumber;
    }
    
    public void setIdNumber(Long idNumber) {
        this.idNumber = idNumber;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
    
    public UserRole getRole() {
        return role;
    }
    
    public void setRole(UserRole role) {
        this.role = role;
    }
    
    public Long getAddressId() {
        return addressId;
    }
    
    public void setAddressId(Long addressId) {
        this.addressId = addressId;
    }
    
    public Address getAddress() {
        return address;
    }
    
    public void setAddress(Address address) {
        this.address = address;
    }
    
    @Override
    public String toString() {
        return "User{" +
                "idNumber=" + idNumber +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", role=" + role +
                ", addressId=" + addressId +
                '}';
    }
}
