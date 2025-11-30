package com.cooksys.twitter.services.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.cooksys.twitter.dtos.CredentialsDto;
import com.cooksys.twitter.dtos.ProfileDto;
import com.cooksys.twitter.dtos.TweetResponseDto;
import com.cooksys.twitter.dtos.UserRequestDto;
import com.cooksys.twitter.dtos.UserResponseDto;
import com.cooksys.twitter.entities.Tweet;
import com.cooksys.twitter.entities.User;
import com.cooksys.twitter.exceptions.BadRequestException;
import com.cooksys.twitter.exceptions.NotAuthorizedException;
import com.cooksys.twitter.mappers.CredentialsMapper;
import com.cooksys.twitter.mappers.ProfileMapper;
import com.cooksys.twitter.mappers.TweetMapper;
import com.cooksys.twitter.mappers.UserMapper;
import com.cooksys.twitter.repositories.TweetRepository;
import com.cooksys.twitter.repositories.UserRepository;
import com.cooksys.twitter.services.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final TweetRepository tweetRepository;
    private final UserMapper userMapper;
    private final CredentialsMapper credentialsMapper;
    private final ProfileMapper profileMapper;
    private final ValidateServiceImpl validateService;
    private final TweetMapper tweetMapper;

    @Override
    public Set<UserResponseDto> getAllUsers() {
        Set<User> userSet = new HashSet<>(userRepository.findAllByDeletedFalse());
        return userMapper.entitiesToDto(userSet);
    }

    @Override
    public UserResponseDto createUser(CredentialsDto credentials, ProfileDto profile) {
        if (credentials == null || profile == null) {
            throw new BadRequestException("Invalid Request (null fields)");
        }
        UserRequestDto userRequest = new UserRequestDto();
        userRequest.setCredentials(credentials);
        userRequest.setProfile(profile);
        validateService.validateCredentials(userRequest.getCredentials());
        validateService.validateProfile(userRequest.getProfile());
        if (validateService.usernameExists(userRequest.getCredentials().getUsername())) {
            if (userRepository.existsByCredentialsUsernameAndDeletedTrue(userRequest.getCredentials().getUsername())) {
                User reactivateUser = userRepository
                        .findByCredentialsUsername(userRequest.getCredentials().getUsername()).get();
                reactivateUser.setCredentials(credentialsMapper.dtoToEntity(userRequest.getCredentials()));
                reactivateUser.setProfile(profileMapper.dtoToEntity(userRequest.getProfile()));
                reactivateUser.setDeleted(false);
                userRepository.saveAndFlush(reactivateUser);
                return userMapper.entityToDto(reactivateUser);
            }
            throw new BadRequestException("Username provided is already taken");
        }

        User newUser = userMapper.dtoToEntity(userRequest);
        newUser.setDeleted(false);
        userRepository.saveAndFlush(newUser);
        return userMapper.entityToDto(newUser);
    }

    @Override
    public UserResponseDto getUser(String username) {
        validateService.validateUsernameAndCheckExists(username);
        User user = userRepository.findByCredentialsUsername(username).get();
        return userMapper.entityToDto(user);
    }

    @Override
    public UserResponseDto updateUser(String username, CredentialsDto credentials, ProfileDto profile) {
        if (credentials == null || profile == null)
            throw new BadRequestException("Invalid Request (null fields)");
        User user = validateService.validateUsernameAndCheckExists(username);
        validateService.validateCredentials(credentials);
        validateService.validateCredentialsPassword(credentials);
        // validateService.validateProfile(profile);
        if (!username.equals(credentials.getUsername()))
            throw new NotAuthorizedException("You are not allowed to make changes to an account that isnt yours");
        UserRequestDto userUpdate = new UserRequestDto();
        userUpdate.setCredentials(credentials);
        userUpdate.setProfile(profile);
        if (userUpdate.getProfile().getEmail() == null) {
            userUpdate.getProfile().setEmail((user.getProfile().getEmail()));
        }
        if (userUpdate.getProfile().getFirstName() == null) {
            userUpdate.getProfile().setFirstName((user.getProfile().getFirstName()));
        }
        if (userUpdate.getProfile().getLastName() == null) {
            userUpdate.getProfile().setLastName((user.getProfile().getLastName()));
        }
        if (userUpdate.getProfile().getPhone() == null) {
            userUpdate.getProfile().setPhone((user.getProfile().getPhone()));
        }
        user.setCredentials(credentialsMapper.dtoToEntity(userUpdate.getCredentials()));
        user.setProfile(profileMapper.dtoToEntity(userUpdate.getProfile()));
        userRepository.saveAndFlush(user);
        return userMapper.entityToDto(user);
    }

    @Override
    public UserResponseDto deleteUser(String username, CredentialsDto credentials) {
        if (credentials == null)
            throw new BadRequestException("Invalid Request (null fields)");
        User user = validateService.validateUsernameAndCheckExists(username);
        validateService.validateCredentialsPassword(credentials);
        if (!username.equals(credentials.getUsername()))
            throw new NotAuthorizedException("You are not allowed to make changes to an account that isnt yours");
        user.setDeleted(true);
        userRepository.saveAndFlush(user);
        return userMapper.entityToDto(user);
    }

    @Override
    public void followUser(String username, CredentialsDto credentials) {
        if (credentials == null)
            throw new BadRequestException("Invalid Request (null fields)");
        validateService.validateUsernameAndCheckExists(username);
        validateService.validateUsernameAndCheckExists(credentials.getUsername());
        validateService.validateCredentialsPassword(credentials);

        User currentUser = userRepository.findByCredentialsUsername(credentials.getUsername()).get();
        User toFollow = userRepository.findByCredentialsUsername(username).get();
        if (currentUser.getFollowing().contains(toFollow)) {
            throw new BadRequestException("You are already following this user");
        }

        currentUser.getFollowing().add(toFollow);
        userRepository.saveAndFlush(currentUser);

        toFollow.getFollowers().add(currentUser);
        userRepository.saveAndFlush(toFollow);
    }

    @Override
    public void unfollowUser(String username, CredentialsDto credentials) {
        if (credentials == null)
            throw new BadRequestException("Invalid Request (null fields)");
        validateService.validateUsernameAndCheckExists(username);
        validateService.validateUsernameAndCheckExists(credentials.getUsername());
        validateService.validateCredentialsPassword(credentials);

        User currentUser = userRepository.findByCredentialsUsername(credentials.getUsername()).get();
        User toUnFollow = userRepository.findByCredentialsUsername(username).get();
        if (!currentUser.getFollowing().contains(toUnFollow)) {
            throw new BadRequestException("You don't follow this user");
        }

        currentUser.getFollowing().remove(toUnFollow);
        userRepository.saveAndFlush(currentUser);

        toUnFollow.getFollowers().remove(currentUser);
        userRepository.saveAndFlush(toUnFollow);

    }

    @Override
    public List<TweetResponseDto> getFeed(String username) {
        validateService.validateUsernameAndCheckExists(username);

        User user = userRepository.findByCredentialsUsername(username).get();
        List<Tweet> sortedTweets = new ArrayList<>(user.getTweets());
        Set<User> following = user.getFollowing();
        following.removeIf(k -> k.getDeleted());
        for (User followedUser : following) {
            List<Tweet> followerTweets = new ArrayList<>(followedUser.getTweets());
            sortedTweets.addAll(followerTweets);
        }
        sortedTweets.removeIf(Tweet::isDeleted);
        Collections.sort(sortedTweets, Comparator.comparing(Tweet::getPosted).reversed());
        return tweetMapper.entitiesToDtos(sortedTweets);
    }

    @Override
    public List<TweetResponseDto> getTweets(String username) {
        validateService.validateUsernameAndCheckExists(username);
        User user = userRepository.findByCredentialsUsername(username).get();
        List<Tweet> sortedTweets = new ArrayList<>(user.getTweets());
        sortedTweets.removeIf(Tweet::isDeleted);
        Collections.sort(sortedTweets, Comparator.comparing(Tweet::getPosted).reversed());
        return tweetMapper.entitiesToDtos(sortedTweets);
    }

    @Override
    public List<TweetResponseDto> getMentions(String username) {
        validateService.validateUsernameAndCheckExists(username);
        List<Tweet> allMentions = tweetRepository
                .findByContentContainingAndDeletedFalseOrderByPostedDesc("@" + username);
        return tweetMapper.entitiesToDtos(allMentions);
    }

    @Override
    public Set<UserResponseDto> getFollowers(String username) {
        validateService.validateUsernameAndCheckExists(username);
        User user = userRepository.findByCredentialsUsername(username).get();
        Set<User> followers = new HashSet<>(user.getFollowers()); // Defensive Copy
        followers.removeIf(k -> k.getDeleted());
        return userMapper.entitiesToDto(followers);
    }

    @Override
    public Set<UserResponseDto> getFollowing(String username) {
        validateService.validateUsernameAndCheckExists(username);
        User user = userRepository.findByCredentialsUsername(username).get();
        Set<User> following = new HashSet<>(user.getFollowing());
        following.removeIf(k -> k.getDeleted());
        return userMapper.entitiesToDto(following);
    }

}
