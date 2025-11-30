package com.cooksys.twitter.services;

import com.cooksys.twitter.dtos.*;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface TweetService {

    List<TweetResponseDto> getAllTweets();

    TweetResponseDto createTweet(TweetRequestDto tweetRequestDto);

    TweetResponseDto getTweet(Long id);

    TweetResponseDto deleteTweet(Long id, CredentialsDto credentialsDto);

    void likeTweet(Long id, CredentialsDto credentialsDto);

    TweetResponseDto replyTweet(Long id, TweetRequestDto tweetRequestDto);

    TweetResponseDto repostTweet(Long id, CredentialsDto credentialsDto);

    List<HashtagDto> getTweetTags(Long id);

    List<UserResponseDto> getLikedTweetUsers(Long id);

    ContextDto getTweetContext(Long id);

    List<TweetResponseDto> getTweetReplies(Long id);

    List<TweetResponseDto> getTweetReposts(Long id);

    List<UserResponseDto> getMentionedTweetUsers(Long id);
}
