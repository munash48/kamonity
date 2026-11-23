package com.kamonity.service;

import com.kamonity.model.AuthSession;
import com.kamonity.model.User;
import com.kamonity.repository.AuthSessionRepository;
import com.kamonity.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {
 private final UserRepository users; private final AuthSessionRepository sessions; private final PasswordEncoder encoder; private final SecureRandom random=new SecureRandom();
 public AuthService(UserRepository users,AuthSessionRepository sessions,PasswordEncoder encoder){this.users=users;this.sessions=sessions;this.encoder=encoder;}
 public record LoginResult(User user,String accessToken){}
 @Transactional(noRollbackFor=AuthFailure.class) public LoginResult login(String email,String password,boolean remember){
  User user=users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).orElse(null);
  if(user==null)throw new AuthFailure("Email or password is incorrect");
  if(user.getLockedUntil()!=null&&user.getLockedUntil().isAfter(Instant.now()))throw new AuthFailure("Account locked for 15 minutes after failed sign-ins.");
  if(user.getPasswordHash()==null||!encoder.matches(password,user.getPasswordHash())){int attempts=user.getFailedAttempts()+1;if(attempts>=5){user.setFailedAttempts(0);user.setLockedUntil(Instant.now().plus(Duration.ofMinutes(15)));}else user.setFailedAttempts(attempts);users.save(user);throw new AuthFailure(attempts>=5?"Account locked for 15 minutes after failed sign-ins.":"Email or password is incorrect");}
  if(!"ACTIVE".equals(user.getStatus()))throw new AuthFailure("Account is not active.");user.setFailedAttempts(0);user.setLockedUntil(null);users.save(user);return issue(user,remember);
 }
 @Transactional(noRollbackFor=AuthFailure.class) public User register(String first,String last,String email,String phone,String password){
  String normalized=email.trim().toLowerCase(Locale.ROOT);String cleanPhone=phone.trim();
  if(users.findByEmail(normalized).isPresent()||users.findByPhone(cleanPhone).isPresent())throw new AuthFailure("An account with these details already exists");
  if(!first.trim().matches("[\\p{L} '-]{2,50}")||!last.trim().matches("[\\p{L} '-]{2,50}"))throw new AuthFailure("Enter valid first and last names.");
  if(!cleanPhone.matches("^\\+[1-9][0-9]{7,14}$"))throw new AuthFailure("Enter a phone number in international format.");
  if(!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{10,}$"))throw new AuthFailure("Password must be at least 10 characters and include uppercase, lowercase, number and symbol.");
  if(java.util.Set.of("Password123!","Welcome123!","Qwerty123!","Admin12345!","Password@123").contains(password))throw new AuthFailure("Choose a less common password.");
  User user=new User(first.trim()+" "+last.trim(),normalized);user.setPhone(cleanPhone);user.setPasswordHash(encoder.encode(password));user.setRole("USER");user.setStatus("ACTIVE");user.setProfileComplete(false);return users.save(user);
 }
 @Transactional public LoginResult issue(User user,boolean remember){byte[] bytes=new byte[48];random.nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);sessions.save(new AuthSession(user,hash(token),Instant.now().plus(remember?Duration.ofDays(30):Duration.ofDays(7))));return new LoginResult(user,token);}
 @Transactional public void logout(String token){if(token!=null)sessions.findActiveWithUser(hash(token),Instant.now()).ifPresent(AuthSession::revoke);}
 @Transactional(readOnly=true) public Optional<User> resolve(String token){if(token==null||token.isBlank())return Optional.empty();return sessions.findActiveWithUser(hash(token),Instant.now()).map(AuthSession::getUser);}
 public int bootstrapLegacyPasswords(String plain,boolean mustChange){int changed=0;for(User user:users.findAll())if(user.getPasswordHash()==null){user.setPasswordHash(encoder.encode(plain));user.setRole("USER");user.setStatus("ACTIVE");user.setProfileComplete(true);user.setMustChangePassword(mustChange);users.save(user);changed++;}return changed;}
 private String hash(String token){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 public static class AuthFailure extends RuntimeException{public AuthFailure(String message){super(message);}}
}
