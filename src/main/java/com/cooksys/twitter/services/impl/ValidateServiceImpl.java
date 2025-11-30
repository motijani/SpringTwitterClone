package com.cooksys.twitter.services.impl;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.cooksys.twitter.dtos.CredentialsDto;
import com.cooksys.twitter.dtos.ProfileDto;
import com.cooksys.twitter.entities.User;
import com.cooksys.twitter.exceptions.BadRequestException;
import com.cooksys.twitter.exceptions.NotFoundException;
import com.cooksys.twitter.repositories.HashtagRepository;
import com.cooksys.twitter.repositories.UserRepository;
import com.cooksys.twitter.services.ValidateService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ValidateServiceImpl implements ValidateService {

    private final HashtagRepository hashtagRepository;

    private final UserRepository userRepository;

    @Override
    public Boolean tagExists(String label) {
        if (label == null || label.trim().isEmpty()) {
            return false;
        }
        return hashtagRepository.findByLabel(label).isPresent();
    }

    @Override
    public Boolean usernameExists(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        return userRepository.findByCredentialsUsername(username).isPresent();
    }

    @Override
    public Boolean usernameAvailable(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        return userRepository.findByCredentialsUsername(username).isEmpty();
    }

    public void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new BadRequestException("Username field is null or an empty string");
        }
    }

    /**
     * Helper method that checks if a username field sent is valid and the username
     * exists in the database
     * 
     * @param username the username to check
     * @return a User object if a user is found based on the username and the
     *         account is not deleted
     */
    public User validateUsernameAndCheckExists(String username) {
        validateUsername(username);
        Optional<User> findUser = userRepository.findByCredentialsUsername(username);
        if (findUser.isEmpty() || findUser.get().getDeleted()) {
            throw new NotFoundException("Account with username not found");
        }
        return findUser.get();
    }

    public void validateCredentials(CredentialsDto credentials) {
        if (credentials == null ||
                isNullOrEmpty(credentials.getUsername()) ||
                isNullOrEmpty(credentials.getPassword())) {
            throw new BadRequestException("Invalid Credentials");
        }
    }

    public void validateProfile(ProfileDto profile) {
        if (profile == null ||
                isNullOrEmpty(profile.getEmail()) ||
                isNullOrEmpty(profile.getFirstName()) ||
                isNullOrEmpty(profile.getLastName()) ||
                isNullOrEmpty(profile.getPhone())) {
            throw new BadRequestException("Invalid Profile Details");
        }
    }

    public void validateCredentialsPassword(CredentialsDto credentials) {
        User checkUser = userRepository.findByCredentialsUsername(credentials.getUsername()).get();
        if (isNullOrEmpty(credentials.getPassword()))
            throw new BadRequestException("Invalid password for pre-existing user");
        if (!credentials.getPassword().equals(checkUser.getCredentials().getPassword())) {
            throw new BadRequestException("Invalid password for pre-existing user");
        }
    }

    private boolean isNullOrEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

}
