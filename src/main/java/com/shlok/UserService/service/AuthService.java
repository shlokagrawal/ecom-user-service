package com.shlok.UserService.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.shlok.UserService.dto.UserDto;
import com.shlok.UserService.exception.InvalidCredentialException;
import com.shlok.UserService.exception.InvalidTokenException;
import com.shlok.UserService.exception.UserNotFoundException;
import com.shlok.UserService.mapper.UserEntityDTOMapper;
import com.shlok.UserService.model.Session;
import com.shlok.UserService.model.SessionStatus;
import com.shlok.UserService.model.User;
import com.shlok.UserService.repository.SessionRepository;
import com.shlok.UserService.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.MacAlgorithm;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMapAdapter;

import javax.crypto.SecretKey;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AuthService {
    private UserRepository userRepository;
    private SessionRepository sessionRepository;
    private BCryptPasswordEncoder bCryptPasswordEncoder;

    public AuthService(UserRepository userRepository, SessionRepository sessionRepository, BCryptPasswordEncoder bCryptPasswordEncoder) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
    }

    public ResponseEntity<UserDto> login(String email, String password) {
        //Get user details from DB
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {
            throw new UserNotFoundException("User for the given email id does not exist");
        }

        User user = userOptional.get();

        //Verify the user password given at the time of login
        if (!bCryptPasswordEncoder.matches(password, user.getPassword())) {
            throw new InvalidCredentialException("Invalid Credentials");
        }

        //token generation
        MacAlgorithm alg = Jwts.SIG.HS256; // HS256 algo added for JWT
        SecretKey key = alg.key().build(); // generating the secret key

        //start adding the claims(payload)
        Map<String, Object> jsonForJWT = new HashMap<>();
        jsonForJWT.put("email", user.getEmail());
        jsonForJWT.put("roles", user.getRoles());
        jsonForJWT.put("createdAt", new Date());
        jsonForJWT.put("expiryAt", new Date(LocalDate.now().plusDays(3).toEpochDay()));

        String token = Jwts.builder()
                .claims(jsonForJWT) // added the claims
                .signWith(key, alg) // added the algo and key
                .compact(); //building the token

        //before session creation - when the user logs in remove the earlier session's token data and change its session status to ENDED.
        List<Session> userSessions = sessionRepository.findSessionByUser_Id(user.getId());
        for (Session session:userSessions){
            session.setToken(null);
            session.setSessionStatus(SessionStatus.ENDED);
            sessionRepository.save(session);
        }

        //session creation
        Session session = new Session();
        session.setSessionStatus(SessionStatus.ACTIVE);
        session.setToken(token);
        session.setUser(user);
        session.setStartedAt(new Date());
        sessionRepository.save(session);

        //generating the response
        UserDto userDto = UserEntityDTOMapper.getUserDTOFromUserEntity(user);

        //setting up the headers
        MultiValueMapAdapter<String, String> headers = new MultiValueMapAdapter<>(new HashMap<>()); // MultiValueMapAdapter is a data structure given by spring boot to send value for header in request, because we don't send tokens from body. It can have single key and multiple value, we can use HashMap<Key, List<Value>> but spring recommends MultiValueMapAdapter.
        headers.add(HttpHeaders.SET_COOKIE,token);


        ResponseEntity<UserDto> response = new ResponseEntity<>(userDto, headers, HttpStatus.OK);

        return response;
    }

    public ResponseEntity<Void> logout(String token, Long userId) {
        SessionStatus sessionStatus = validate(token, userId);
        if (sessionStatus.equals(SessionStatus.ENDED)){
            throw new InvalidTokenException("User already logged out");
        }
        Optional<Session> sessionOptional = sessionRepository.findByTokenAndUser_Id(token, userId);
        Session session = sessionOptional.get();
        session.setSessionStatus(SessionStatus.ENDED);
        session.setToken(null);
        sessionRepository.save(session);
        return ResponseEntity.ok().build();
    }

    public UserDto signUp(String email, String password) {
        User user = new User();
        user.setEmail(email);
        user.setPassword(bCryptPasswordEncoder.encode(password));
        User savedUser = userRepository.save(user);
        return UserDto.from(savedUser);
    }

    public SessionStatus validate(String token, Long userId) {

        // Check if token is not null
        if (token == null) {
            throw new InvalidTokenException("Token is invalid");
        }

        // TODO: Check expiry
        // Jwts Parser -> Parse the encoded JWT token to read the claims
        DecodedJWT decodedJWT = JWT.decode(token);

        // Print & Read all claims
        Map<String, Claim> claims = decodedJWT.getClaims();
        for (Map.Entry<String, Claim> entry : claims.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }

        // Check expiry
        long expiryTime = claims.get("expiryAt").asLong();
        if (expiryTime < LocalDate.now().toEpochDay()) {
            return SessionStatus.ENDED;
        }

        // Verifying from DB if session exists
        Optional<Session> sessionOptional = sessionRepository.findByTokenAndUser_Id(token, userId);

        // As we know token is unique, we can also find only by token,
        // but for best practices, we use findByTokenAndUser_Id();
        if (sessionOptional.isEmpty() || sessionOptional.get().getSessionStatus().equals(SessionStatus.ENDED)) {
            throw new InvalidTokenException("Token is invalid");
        }

        return SessionStatus.ACTIVE;
    }


    public ResponseEntity<List<Session>> getAllSession() {
        List<Session> sessions = sessionRepository.findAll();
        return ResponseEntity.ok(sessions);
    }

    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }
}

/*
    MultiValueMapAdapter is map with single key and multiple values
    Headers
    Key     Value
    Token   """
    Accept  application/json, text, images

 */
