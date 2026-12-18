package com.github.matheusmarqs1.study_slot.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.github.matheusmarqs1.study_slot.dto.request.CreateUserRequest;
import com.github.matheusmarqs1.study_slot.dto.request.UpdateUserRequest;
import com.github.matheusmarqs1.study_slot.dto.response.UserResponse;
import com.github.matheusmarqs1.study_slot.entity.User;
import com.github.matheusmarqs1.study_slot.exception.BusinessRuleException;
import com.github.matheusmarqs1.study_slot.exception.ResourceNotFoundException;
import com.github.matheusmarqs1.study_slot.repository.UserRepository;

@Service
public class UserService {
    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserResponse> findAll(){
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    public UserResponse findById(Long id){
        return UserResponse.from(userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id)));
    }

    public UserResponse create(CreateUserRequest request){
        checkEmailIsUnique(request.email(), null);

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .build();
        return UserResponse.from(userRepository.save(user));
    }

    public UserResponse update(Long id, UpdateUserRequest request){
        User existingUser = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
        
        checkEmailIsUnique(request.email(), id);

        existingUser.setName(request.name());
        existingUser.setEmail(request.email());
        return UserResponse.from(userRepository.save(existingUser));
    }

    public void delete(Long id){
        if(!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User", id);
        }
        userRepository.deleteById(id);
    }

    private void checkEmailIsUnique(String email, Long userId){
        boolean duplicateEmailExists = userId == null ? userRepository.existsByEmail(email) : userRepository.existsByEmailAndIdNot(email, userId);
        if(duplicateEmailExists) {
            throw new BusinessRuleException("The email is already in use");
        }
    }
}
