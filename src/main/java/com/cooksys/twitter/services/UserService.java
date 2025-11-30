package com.cooksys.twitter.services;

import java.util.List;
import java.util.Set;

import com.cooksys.twitter.dtos.CredentialsDto;
import com.cooksys.twitter.dtos.ProfileDto;
import com.cooksys.twitter.dtos.TweetResponseDto;
import com.cooksys.twitter.dtos.UserResponseDto;

public interface UserService {
        Set<UserResponseDto> getAllUsers();

        UserResponseDto createUser(CredentialsDto Credentials, ProfileDto profile);

        UserResponseDto getUser(String username);

        UserResponseDto updateUser(String username, CredentialsDto credentials, ProfileDto profile);

        UserResponseDto deleteUser(String username, CredentialsDto credentials);

        void followUser(String username, CredentialsDto credentials);

        void unfollowUser(String username, CredentialsDto credentials);

        List<TweetResponseDto> getFeed(String username);

        List<TweetResponseDto> getTweets(String username);

        List<TweetResponseDto> getMentions(String username);

        Set<UserResponseDto> getFollowers(String username);

        Set<UserResponseDto> getFollowing(String username);

}
