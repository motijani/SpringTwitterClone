package com.cooksys.twitter.entities;

import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@NoArgsConstructor
@Getter
@Setter
public class Profile {
    private String firstName;

    private String lastName;

    private String email;
    
    private String phone;
}
