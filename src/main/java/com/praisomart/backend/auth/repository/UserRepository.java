package com.praisomart.backend.auth.repository;

import com.praisomart.backend.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


import java.util.Optional;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User,Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPhoneNumber(String phoneNumber);

    long countByRole(String role);

    List<User> findByRole(String role);

    List<User> findByRoleIn(List<String> roles);

}
