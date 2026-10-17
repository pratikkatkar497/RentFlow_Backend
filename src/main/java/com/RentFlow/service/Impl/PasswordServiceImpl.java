package com.RentFlow.service.Impl;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.RentFlow.dto.request.ChangePasswordRequestDTO;
import com.RentFlow.entity.User;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.PasswordService;

@Service
public class PasswordServiceImpl implements PasswordService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void changePassword(
            ChangePasswordRequestDTO request) {

        // -----------------------------------------------------
        // Get currently authenticated user
        // -----------------------------------------------------

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new BadRequestException(
                    "User is not authenticated");
        }

        String email =
                authentication.getName();

        // -----------------------------------------------------
        // Find current user
        // -----------------------------------------------------

        User user =
                userRepository.findByEmail(email)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        // -----------------------------------------------------
        // Verify current password
        // -----------------------------------------------------

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "Current password is incorrect");
        }

        // -----------------------------------------------------
        // Verify confirmation password
        // -----------------------------------------------------

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new BadRequestException(
                    "New password and confirm password do not match");
        }

        // -----------------------------------------------------
        // Prevent reusing current password
        // -----------------------------------------------------

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "New password must be different from current password");
        }

        // -----------------------------------------------------
        // Encode and save new password
        // -----------------------------------------------------

        user.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()));

        userRepository.save(user);
    }
}