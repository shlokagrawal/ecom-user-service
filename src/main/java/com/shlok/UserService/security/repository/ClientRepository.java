package com.shlok.UserService.security.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.shlok.UserService.security.model.Client;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, String> {
    Optional<Client> findByClientId(String clientId);
}