package com.main.controllers;


import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.main.entities.Users;
import com.main.login.ApiError;
import com.main.login.LoginRequest;
import com.main.login.MeResponse;
import com.main.repositories.UserRepository;
import com.main.services.JwtService;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;


@RestController
@RequestMapping("/api")
public class UserController
{
    private static final Logger log = LoggerFactory.getLogger(UserController.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;

    private final JavaMailSender emailSender;

    private final JwtService jwtService;

    private final String appUrl;

    public UserController(UserRepository userRepository, JavaMailSender emailSender, JwtService jwtService,
                          @Value("${app.url}") String appUrl)
    {
        this.userRepository = userRepository;
        this.emailSender = emailSender;
        this.jwtService = jwtService;
        this.appUrl = appUrl;
    }

    private boolean sendMail(String to, String subject, String html)
    {
        try
        {
            MimeMessage message = emailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "utf-8");
            helper.setFrom("Patric@domek.com");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            emailSender.send(message);
            return true;
        }
        catch (MailException | MessagingException e)
        {
            log.error("Nie udalo sie wyslac maila do {}", to, e);
            return false;
        }
    }

    private String newToken()
    {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    //post

    @PostMapping("/register")
    public ResponseEntity<ApiError> createAccount(@RequestBody LoginRequest loginRequest)
    {
        String username = loginRequest.getUsername();
        String password = loginRequest.getPassword();
        if(!jwtService.patternMatches(username))
        {
            return ResponseEntity.badRequest().body(new ApiError("INVALID_EMAIL"));
        }
        if(!jwtService.passwordValid(password))
        {
            return ResponseEntity.badRequest().body(new ApiError("INVALID_PASSWORD"));
        }
        if(userRepository.getUserByName(username) == null)
        {
            String authToken = newToken();
            userRepository.addUserWithEmailAuth(username, jwtService.PasswordEncrypt(password), authToken);
            sendMail(username, "Welcome",
                    "<a href=" + appUrl + "/auth?auth_token=" + authToken + ">Authenticate</a>");
        }
        else
        {
            sendMail(username, "Account",
                    "You tried to create account with email that already exist in our database!");
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping("/auth")
    public ResponseEntity<ApiError> authenticateAccount(@RequestBody String auth_token)
    {
        Users user = userRepository.emailAuth(auth_token);
        if(user == null)
        {
            return ResponseEntity.status(HttpStatus.GONE).body(new ApiError("LINK_EXPIRED"));
        }
        userRepository.updateUserAuth(user.getId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/password")
    public void remindPassword(@RequestBody String email)
    {
        Users user = userRepository.getUserByName(email);
        if(user == null)
        {
            return;
        }
        String passwordToken = newToken();
        userRepository.savePasswordRemind(user, passwordToken);
        sendMail(user.getUsername(), "Password reset",
                "<a href=" + appUrl + "/password-reset?token=" + passwordToken + ">Reset password</a>");
    }

    @PostMapping("/password_reset")
    public ResponseEntity<ApiError> resetPassword(@RequestBody String[] tablepass)
    {
        if(tablepass.length < 2 || !jwtService.passwordValid(tablepass[1]))
        {
            return ResponseEntity.badRequest().body(new ApiError("INVALID_PASSWORD"));
        }
        if(!userRepository.updatePassword(tablepass[0], jwtService.PasswordEncrypt(tablepass[1])))
        {
            return ResponseEntity.status(HttpStatus.GONE).body(new ApiError("LINK_EXPIRED"));
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping("/login")
    public ResponseEntity<ApiError> authenticateAndGetToken(@RequestBody LoginRequest loginRequest)
    {
        Users user = userRepository.getUserByName(loginRequest.getUsername());
        if(user == null || !jwtService.validatePassword(loginRequest.getPassword(), user))
        {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError("INVALID_CREDENTIALS"));
        }
        if(!user.isEnabled())
        {
            String refreshedToken = newToken();
            userRepository.refreshEmailAuth(user, refreshedToken);
            sendMail(user.getUsername(), "AccountRemind",
                    "<h2> You try to login with user who is not authenticated, click link below to authenticate<br></h2>"
                    + "<a href=" + appUrl + "/auth?auth_token=" + refreshedToken + ">Authenticate</a>");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError("ACCOUNT_NOT_ACTIVATED"));
        }
        String jwt = jwtService.generateToken(loginRequest.getUsername(), user);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokenCookie(jwt, Duration.ofHours(1)).toString())
                .build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout()
    {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokenCookie("", Duration.ZERO).toString())
                .build();
    }

    private ResponseCookie tokenCookie(String value, Duration maxAge)
    {
        return ResponseCookie.from("token", value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me(@AuthenticationPrincipal Users user)
    {
        return ResponseEntity.ok(new MeResponse(user.getUsername(), user.getRole()));
    }

    @GetMapping("/getUsers")
    public ResponseEntity<List<Users>> getUsers()
    {
        return ResponseEntity.ok(userRepository.getAllUsers());
    }
}


