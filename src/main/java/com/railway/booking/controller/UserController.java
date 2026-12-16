
package com.railway.booking.controller;

import com.railway.booking.entity.User;
import com.railway.booking.service.UserService;
import com.railway.booking.validation.OnCreate;
import com.railway.booking.validation.OnUpdate;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.groups.Default;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserService userService;

    // Constructor
    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Add User
    @PostMapping
    public ResponseEntity<User> addUser(
            @RequestBody
            @Validated({OnCreate.class, Default.class}) User user) {

        User savedUser = userService.addUser(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedUser);
    }

    // Get All Users
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    // Login User
    @PostMapping("/login")
    public ResponseEntity<User> loginUser(
        @RequestBody Map<String, String> loginDetails) {

        String email = loginDetails.get("email");
        String password = loginDetails.get("password");

        User user = userService.loginUser(email, password);

        return ResponseEntity.ok(user);
    }

    // Get User By ID
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    // Delete User
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    // Update User
    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(
            @PathVariable Integer id,
            @RequestBody
            @Validated({OnUpdate.class, Default.class}) User user) {

        return ResponseEntity.ok(userService.updateUser(id, user));
    }
}
