package com.cooksys.twitter.services.impl;

import com.cooksys.twitter.dtos.HashtagDto;
import com.cooksys.twitter.dtos.TweetResponseDto;
import com.cooksys.twitter.entities.Hashtag;
import com.cooksys.twitter.entities.Tweet;
import com.cooksys.twitter.mappers.HashtagMapper;
import com.cooksys.twitter.mappers.TweetMapper;
import com.cooksys.twitter.repositories.HashtagRepository;
import com.cooksys.twitter.repositories.TweetRepository;
import com.cooksys.twitter.services.HashtagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class HashtagServiceImpl implements HashtagService {

    private final HashtagRepository hashtagRepository;
    private final HashtagMapper hashtagMapper;
    private final TweetRepository tweetRepository;
    private final TweetMapper tweetMapper;
    private final ValidateServiceImpl validateService;

    @Override
    public List<HashtagDto> getAllHashtags() {
        List<Hashtag> result = new ArrayList<>(hashtagRepository.findAll());
        return hashtagMapper.entitiesToDtos(result);
    }

    @Override
    public List<TweetResponseDto> getLabelHashtags(String label) {
        if (!validateService.tagExists(label) || hashtagRepository.findByLabel(label).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Hashtag not found");
        }

        List<Tweet> result = new ArrayList<>(tweetRepository.findByContentContainingAndDeletedFalseOrderByPostedDesc("#" + label));
        return tweetMapper.entitiesToDtos(result);
    }
}
