package com.cooksys.twitter.exceptions;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;


@AllArgsConstructor
@Getter
@Setter
public class NotAuthorizedException extends RuntimeException {

    private String message;
}
