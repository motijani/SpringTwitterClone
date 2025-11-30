package com.cooksys.twitter.entities;

import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;



@Embeddable
@NoArgsConstructor
@Getter
@Setter
public class Credentials {

    private String username;

    private String password;


}
