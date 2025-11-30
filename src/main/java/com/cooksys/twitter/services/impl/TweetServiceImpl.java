package com.cooksys.twitter.services.impl;

import com.cooksys.twitter.dtos.*;
import com.cooksys.twitter.entities.Hashtag;
import com.cooksys.twitter.entities.Tweet;
import com.cooksys.twitter.entities.User;
import com.cooksys.twitter.mappers.HashtagMapper;
import com.cooksys.twitter.mappers.TweetMapper;
import com.cooksys.twitter.mappers.UserMapper;
import com.cooksys.twitter.repositories.HashtagRepository;
import com.cooksys.twitter.repositories.TweetRepository;
import com.cooksys.twitter.repositories.UserRepository;
import com.cooksys.twitter.services.TweetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class TweetServiceImpl implements TweetService  {

    private final TweetMapper tweetMapper;
    private final UserMapper userMapper;
    private final HashtagMapper hashtagMapper;
    private final TweetRepository tweetRepository;
    private final UserRepository userRepository;
    private final ValidateServiceImpl validateService;
    private final UserServiceImpl userService;
    private final HashtagRepository hashtagRepository;

    private void processMentionsAndHashtags(Tweet tweet) {
        String content = tweet.getContent();
        if (content == null || content.isEmpty()) {
            return;
        }

        // mention regex
        Pattern mentionPattern = Pattern.compile("@([a-zA-Z0-9_]+)");
        Matcher matcher = mentionPattern.matcher(content);

        Set<User> usersMentioned = new HashSet<>();

        while (matcher.find()) {
            String username = matcher.group(1);
            Optional<User> user = userRepository.findByCredentialsUsername(username);

            if (user.isPresent() && !user.get().getDeleted()) {
                usersMentioned.add(user.get());
            }
        }

        tweet.setUserMentions(usersMentioned);

        // hashtag regex
        Pattern hashtagPattern = Pattern.compile("#([a-zA-Z0-9_]+)");
        matcher = hashtagPattern.matcher(content);

        Set<Hashtag> hashtagsUsed = new HashSet<>();

        while (matcher.find()) {
            String currHashtag = matcher.group(1);
            Optional<Hashtag> hashtag = hashtagRepository.findByLabel(currHashtag);

            if (!hashtag.isPresent()) {
                Hashtag newHashtag = new Hashtag();
                newHashtag.setLabel(currHashtag);
                newHashtag.setFirstUsed(Timestamp.valueOf(LocalDateTime.now()));
                newHashtag.setLastUsed(Timestamp.valueOf(LocalDateTime.now()));
                hashtagRepository.saveAndFlush(newHashtag);
                hashtagsUsed.add(newHashtag);
            } else {
                hashtag.get().setLastUsed(Timestamp.valueOf(LocalDateTime.now()));
                hashtagRepository.saveAndFlush(hashtag.get());
                hashtagsUsed.add(hashtag.get());
            }
        }

        tweet.setHashtags(hashtagsUsed);
    }

    private void descendingReplies(Tweet tweet, List<TweetResponseDto> totalReplies) {
        List<Tweet> replies = tweetRepository.findByInReplyToAndDeletedFalseOrderByPostedDesc(tweet);
        for (Tweet reply : replies) {
            totalReplies.add(tweetMapper.entityToDto(reply));
            descendingReplies(reply, totalReplies);
        }
    }

    @Override
    public List<TweetResponseDto> getAllTweets() {
        return tweetMapper.entitiesToDtos(tweetRepository.findAllByDeletedFalseOrderByPostedDesc());
    }

    @Override
    public TweetResponseDto createTweet(TweetRequestDto tweetRequestDto) {
        validateService.validateCredentials(tweetRequestDto.getCredentials());
        if (tweetRequestDto.getContent() == null || tweetRequestDto.getContent().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tweet content cannot be empty");
        }

        Optional<User> user = userRepository.findByCredentialsUsername(tweetRequestDto.getCredentials().getUsername());
        if (user.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid user");
        };

        Tweet newTweet = tweetMapper.dtoToEntity(tweetRequestDto);
        newTweet.setAuthor(user.get());
        newTweet.setContent(tweetRequestDto.getContent());

        processMentionsAndHashtags(newTweet);
        tweetRepository.saveAndFlush(newTweet);

        return tweetMapper.entityToDto(newTweet);
    }

    @Override
    public TweetResponseDto getTweet(Long id) {
        Optional<Tweet> tweet = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweet.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tweet content cannot be empty");
        }
        return tweetMapper.entityToDto(tweet.get());
    }

    @Override
    public TweetResponseDto deleteTweet(Long id, CredentialsDto credentialsDto) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        };

        if (credentialsDto == null || !tweetOpt.get().getAuthor().getCredentials().getUsername().equals(credentialsDto.getUsername())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authorized to delete this tweet");
        }

        tweetOpt.get().setDeleted(true);
        tweetRepository.saveAndFlush(tweetOpt.get());
        return tweetMapper.entityToDto(tweetOpt.get());
    }

    @Override
    public void likeTweet(Long id, CredentialsDto credentialsDto) {
        if (credentialsDto == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credentials required");
        }

        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        Optional<User> userOpt = userRepository.findByCredentialsUsername(credentialsDto.getUsername());
        if (userOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Invalid user");
        }

        Tweet tweet = tweetOpt.get();
        User user = userOpt.get();

        Set<User> userLikes = new HashSet<>(tweet.getUserLikes());
        userLikes.add(user);
        tweet.setUserLikes(userLikes);

        tweetRepository.saveAndFlush(tweet);
    }

    @Override
    public TweetResponseDto replyTweet(Long id, TweetRequestDto tweetRequestDto) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Parent tweet not found");
        }

        if (tweetRequestDto.getContent() == null || tweetRequestDto.getContent().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply cannot be empty");
        }

        Optional<User> userOpt = userRepository.findByCredentialsUsername(tweetRequestDto.getCredentials().getUsername());
        if (userOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Invalid user");
        }

        Tweet tweet = tweetOpt.get();
        User user = userOpt.get();

        Tweet newTweet = tweetMapper.dtoToEntity(tweetRequestDto);
        newTweet.setAuthor(user);
        newTweet.setContent(tweetRequestDto.getContent());
        newTweet.setInReplyTo(tweet);

        processMentionsAndHashtags(newTweet);
        tweetRepository.saveAndFlush(newTweet);

        return tweetMapper.entityToDto(newTweet);
    }

    @Override
    public TweetResponseDto repostTweet(Long id, CredentialsDto credentialsDto) {
        if (credentialsDto == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credentials required");
        }

        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        Optional<User> userOpt = userRepository.findByCredentialsUsername(credentialsDto.getUsername());
        if (userOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Invalid user");
        }

        Tweet tweet = tweetOpt.get();
        User user = userOpt.get();

        Tweet newTweet = new Tweet();
        newTweet.setAuthor(user);
        newTweet.setPosted(Timestamp.valueOf(LocalDateTime.now()));
        newTweet.setRepostOf(tweet);

        tweetRepository.saveAndFlush(newTweet);

        return tweetMapper.entityToDto(newTweet);
    }

    @Override
    public List<HashtagDto> getTweetTags(Long id) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        return hashtagMapper.entitiesToDtos(new ArrayList<>(tweetOpt.get().getHashtags()));
    }

    @Override
    public List<UserResponseDto> getLikedTweetUsers(Long id) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        return new ArrayList<>(userMapper.entitiesToDto(tweetOpt.get().getUserLikes()));
    }

    @Override
    public ContextDto getTweetContext(Long id) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        Tweet tweet = tweetOpt.get();

        List<TweetResponseDto> before = new ArrayList<>();
        Tweet curr = tweet.getInReplyTo();

        while (curr != null) {
            if (!curr.isDeleted()) {
                before.addFirst(tweetMapper.entityToDto(curr));
            }
            curr = curr.getInReplyTo();
        }

        List<TweetResponseDto> after = new ArrayList<>();
        descendingReplies(tweet, after);

        ContextDto context = new ContextDto();
        context.setTarget(tweetMapper.entityToDto(tweet));
        context.setBefore(before);
        context.setAfter(after);

        return context;
    }

    @Override
    public List<TweetResponseDto> getTweetReplies(Long id) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        return tweetMapper.entitiesToDtos(tweetRepository.findByInReplyToAndDeletedFalseOrderByPostedDesc(tweetOpt.get()));
    }

    @Override
    public List<TweetResponseDto> getTweetReposts(Long id) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        return tweetMapper.entitiesToDtos(tweetRepository.findByRepostOfAndDeletedFalseOrderByPostedDesc(tweetOpt.get()));
    }

    @Override
    public List<UserResponseDto> getMentionedTweetUsers(Long id) {
        Optional<Tweet> tweetOpt = tweetRepository.findByIdAndDeletedFalse(id);
        if (tweetOpt.isEmpty() || tweetOpt.get().isDeleted()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tweet not found");
        }

        return new ArrayList<>(userMapper.entitiesToDto(tweetOpt.get().getUserMentions()));
    }
}
