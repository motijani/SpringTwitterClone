package com.cooksys.twitter.services;

import com.cooksys.twitter.dtos.HashtagDto;
import com.cooksys.twitter.dtos.TweetResponseDto;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface HashtagService {

    List<HashtagDto> getAllHashtags();

    List<TweetResponseDto> getLabelHashtags(String label);
}
