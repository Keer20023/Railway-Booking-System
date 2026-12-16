
package com.railway.booking.service;

import com.railway.booking.entity.User;
import com.railway.booking.repository.UserRepository;
import com.railway.booking.repository.BookingRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            BookingRepository bookingRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
    }
    // Add User
    public User addUser(User user) {

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already exists"
            );
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        return userRepository.save(user);
    }

    // Get All Users
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Get User By ID
    public User getUserById(Integer userId) {

         return userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(
               HttpStatus.NOT_FOUND,
              "User ID does not exist"
            ));
    }

    // Login User
    public User loginUser(String email, String password) {

        User user = userRepository.findByEmail(email);

        if (user == null ||
           !passwordEncoder.matches(password, user.getPassword())) {

            throw new ResponseStatusException(
               HttpStatus.UNAUTHORIZED,
               "Invalid email or password"
            );
        }

         return user;
    }

    // Delete User
    public void deleteUser(Integer userId) {

        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(
               HttpStatus.NOT_FOUND,
               "User ID does not exist"
            );
        }

        if (bookingRepository.existsByUserId(userId)) {
            throw new ResponseStatusException(
               HttpStatus.BAD_REQUEST,
              "Cannot delete a user who has booking records"
            );
        }

        userRepository.deleteById(userId);
    }

   // Update User
   public User updateUser(Integer userId, User updatedUser) {

          User existingUser = userRepository.findById(userId)
              .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
               "User ID does not exist"
            ));

        if (userRepository.existsByEmailAndUserIdNot(
              updatedUser.getEmail(), userId)) {

                throw new ResponseStatusException(
                  HttpStatus.CONFLICT,
                 "Email already exists"
           );
        }

            existingUser.setName(updatedUser.getName());
            existingUser.setEmail(updatedUser.getEmail());
            existingUser.setPhone(updatedUser.getPhone());

    // Update password only if a new password is provided
        if (updatedUser.getPassword() != null
            && !updatedUser.getPassword().isBlank()) {

             existingUser.setPassword(
             passwordEncoder.encode(updatedUser.getPassword())
            );
        }

         return userRepository.save(existingUser);
    }
}
