package com.cooksys.twitter.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.cooksys.twitter.entities.Tweet;

@Repository
public interface TweetRepository extends JpaRepository<Tweet, Long> {
    List<Tweet> findByContentContainingAndDeletedFalseOrderByPostedDesc(String content);

    List<Tweet> findAllByDeletedFalseOrderByPostedDesc();

    Optional<Tweet> findByIdAndDeletedFalse(Long id);

    List<Tweet> findByInReplyToAndDeletedFalseOrderByPostedDesc(Tweet tweet);

    List<Tweet> findByRepostOfAndDeletedFalseOrderByPostedDesc(Tweet tweet);
}
