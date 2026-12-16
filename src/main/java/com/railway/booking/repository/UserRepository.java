package com.railway.booking.repository;

import com.railway.booking.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Integer> {
    boolean existsByEmail(String email);
    User findByEmail(String email);

    boolean existsByEmailAndUserIdNot(String email, Integer userId);

}