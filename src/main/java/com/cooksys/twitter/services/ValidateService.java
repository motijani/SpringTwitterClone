package com.cooksys.twitter.services;

public interface ValidateService {

    Boolean tagExists(String label);

    Boolean usernameExists(String username);

    Boolean usernameAvailable(String username);


}
