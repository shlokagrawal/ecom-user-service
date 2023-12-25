package com.shlok.UserService.model;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity(name = "ECOM_USERS")
@Getter
@Setter
public class User extends BaseModel{
    private String email;
    private String password;
    @ManyToMany
    private Set<Role> roles = new HashSet<>(); // whenever you have 1:M or M:M thing it's better to use Sets(Industry standards) instead of Lists, because set ensure that there is no duplicate data.
}
