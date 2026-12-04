package com.railway.booking.service;

import com.railway.booking.entity.User;
import com.railway.booking.repository.UserRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    // Constructor
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Add User
    public User addUser(User user) {
        return userRepository.save(user);
    }

    // Get All Users
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Get User By ID
    public User getUserById(Integer userId) {
        return userRepository.findById(userId).orElse(null);
    }

    // Delete User
    public void deleteUser(Integer userId) {
        userRepository.deleteById(userId);
    }

    // Update User
    public User updateUser(Integer userId, User updatedUser) {


           User existingUser = userRepository.findById(userId).orElse(null);


            if (existingUser != null) {
                 existingUser.setName(updatedUser.getName());
                 existingUser.setEmail(updatedUser.getEmail());
                 existingUser.setPhone(updatedUser.getPhone());
                 existingUser.setPassword(updatedUser.getPassword());


                 return userRepository.save(existingUser);

                }


         return null;
    }
}