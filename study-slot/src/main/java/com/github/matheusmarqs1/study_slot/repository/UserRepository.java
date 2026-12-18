package com.github.matheusmarqs1.study_slot.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.github.matheusmarqs1.study_slot.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    Optional<User> findByEmail(String email);

}
