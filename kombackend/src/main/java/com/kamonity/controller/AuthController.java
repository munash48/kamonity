package com.kamonity.controller;

import com.kamonity.model.User;
import com.kamonity.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import com.kamonity.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
 private final AuthService auth; private final UserRepository users; private final JdbcTemplate jdbc;
 public AuthController(AuthService auth,UserRepository users,JdbcTemplate jdbc){this.auth=auth;this.users=users;this.jdbc=jdbc;}
 @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest req,HttpServletResponse response){try{var result=auth.login(req.email(),req.password(),req.keepMeLoggedIn());response.setHeader("Authorization","Bearer "+result.accessToken());return view(result.user(),result.accessToken());}catch(AuthService.AuthFailure e){throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,e.getMessage());}}
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public AuthResponse register(@Valid @RequestBody RegisterRequest req,HttpServletResponse response){try{User user=auth.register(req.firstName(),req.lastName(),req.email(),req.phone(),req.password());var session=auth.issue(user,req.keepMeLoggedIn());response.setHeader("Authorization","Bearer "+session.accessToken());return view(user,session.accessToken());}catch(AuthService.AuthFailure e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,e.getMessage());}}
 @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT) public void logout(@RequestHeader(value="Authorization",required=false)String header){auth.logout(bearer(header));}
 @GetMapping("/me") public AuthResponse me(@RequestHeader(value="Authorization",required=false)String header){User user=auth.resolve(bearer(header)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in."));return view(user,bearer(header));}
 @PutMapping("/me/profile") @org.springframework.transaction.annotation.Transactional public AuthResponse completeProfile(@RequestHeader(value="Authorization",required=false)String header,@Valid @RequestBody ProfileRequest profile){User user=auth.resolve(bearer(header)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in."));if(profile.dateOfBirth().isAfter(java.time.LocalDate.now().minusYears(13))||profile.interestTags().size()<1||profile.interestTags().size()>5)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Complete all required profile fields.");String tags=String.join(",",profile.interestTags().stream().map(String::trim).distinct().toList());jdbc.update("INSERT INTO user_profiles(user_id,date_of_birth,gender,country,district_or_city,occupation,bio,interest_tags,completed_at) VALUES(?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP(6)) ON DUPLICATE KEY UPDATE date_of_birth=VALUES(date_of_birth),gender=VALUES(gender),country=VALUES(country),district_or_city=VALUES(district_or_city),occupation=VALUES(occupation),bio=VALUES(bio),interest_tags=VALUES(interest_tags),completed_at=CURRENT_TIMESTAMP(6)",user.getId(),profile.dateOfBirth(),profile.gender(),profile.country(),profile.districtOrCity(),profile.occupation(),profile.bio().trim(),tags);user.setProfileComplete(true);users.save(user);return view(user,bearer(header));}
 @PostMapping("/test-users/bootstrap") public Map<String,Integer> bootstrap(@RequestHeader(value="X-Test-Bootstrap-Key",required=false)String key,@Value("${KOMMUNITY_TEST_BOOTSTRAP_KEY:}")String expected,@Value("${KOMMUNITY_TEST_USER_PASSWORD:}")String password){if(expected.isBlank()||!expected.equals(key)||password.isBlank())throw new ResponseStatusException(HttpStatus.NOT_FOUND);return Map.of("updated",auth.bootstrapLegacyPasswords(password,false));}
 @PutMapping("/password") public AuthResponse changeOwnPassword(@RequestHeader(value="Authorization",required=false)String header,@Valid @RequestBody PasswordUpdate request){User user=auth.resolve(bearer(header)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in."));if(!request.newPassword().matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{10,128}$"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be at least 10 characters and include uppercase, lowercase, number and symbol.");var encoder=new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(12);if(user.getPasswordHash()==null||!encoder.matches(request.currentPassword(),user.getPasswordHash()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Current password is incorrect.");user.setPasswordHash(encoder.encode(request.newPassword()));user.setMustChangePassword(false);users.save(user);return view(user,bearer(header));}
 @PutMapping("/password/change") public AuthResponse changePassword(@RequestHeader(value="Authorization",required=false)String header,@Valid @RequestBody ChangePassword req){User user=auth.resolve(bearer(header)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in."));if(!user.isMustChangePassword())throw new ResponseStatusException(HttpStatus.CONFLICT,"Password change is not required.");try{user.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(12).encode(req.password()));user.setMustChangePassword(false);users.save(user);return view(user,bearer(header));}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password does not meet requirements.");}}
 private AuthResponse view(User u,String token){return new AuthResponse(u.getId(),u.getName(),u.getEmail(),u.getRole(),u.getStatus(),u.isProfileComplete(),u.isMustChangePassword(),u.getAvatarUrl(),token);}
 private String bearer(String header){return header!=null&&header.startsWith("Bearer ")?header.substring(7):null;}
 public record LoginRequest(@NotBlank @Email String email,@NotBlank String password,boolean keepMeLoggedIn){}
 public record RegisterRequest(@NotBlank @Size(min=2,max=50)String firstName,@NotBlank @Size(min=2,max=50)String lastName,@NotBlank @Email String email,@NotBlank String phone,@NotBlank String password,boolean keepMeLoggedIn){}
 public record PasswordUpdate(@NotBlank String currentPassword,@NotBlank @Size(min=10,max=128)String newPassword){}
 public record ChangePassword(@NotBlank @Size(min=10,max=128)String password){}
 public record ProfileRequest(@NotNull java.time.LocalDate dateOfBirth,@NotBlank String gender,@NotBlank String country,@NotBlank String districtOrCity,@NotBlank @Size(max=80)String occupation,@NotBlank @Size(min=20,max=300)String bio,@NotNull java.util.List<@NotBlank String> interestTags){}
 public record AuthResponse(Long id,String name,String email,String role,String status,boolean profileComplete,boolean mustChangePassword,String avatarUrl,String accessToken){}
}
