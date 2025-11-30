package com.cooksys.twitter.mappers;

import org.mapstruct.Mapper;

import com.cooksys.twitter.dtos.ProfileDto;
import com.cooksys.twitter.entities.Profile;

@Mapper(componentModel = "spring")
public interface ProfileMapper {
    
    ProfileDto entityToDto(Profile profile);

    Profile dtoToEntity(ProfileDto profile);
}
