package com.kamonity.config;

import com.kamonity.model.User;
import com.kamonity.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class WriteAccess {
 private final UserRepository users;
 public WriteAccess(UserRepository users){this.users=users;}
 public User requireUser(Long claimedId,boolean requireComplete){
  Authentication auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth==null||!auth.isAuthenticated()||"anonymousUser".equals(auth.getPrincipal()))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in.");
  Long id=null;
  if(auth.getPrincipal() instanceof User principalUser)id=principalUser.getId();
  else if(auth.getPrincipal() instanceof Long principalId)id=principalId;
  else if(auth.getPrincipal() instanceof Number number)id=number.longValue();
  else if(auth.getPrincipal() instanceof org.springframework.security.core.userdetails.UserDetails details)id=users.findByName(details.getUsername()).map(User::getId).orElse(null);
  else if(auth instanceof JwtAuthenticationToken jwt){String claim=jwt.getToken().getClaimAsString("user_id");try{id=claim==null?Long.parseLong(jwt.getToken().getSubject()):Long.parseLong(claim);}catch(Exception ignored){}}
  if(id==null && auth.getPrincipal() instanceof String principalName)id=users.findByName(principalName).map(User::getId).orElseGet(()->users.findByEmail(principalName).map(User::getId).orElse(null));
  if(id==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in.");
  if(claimedId!=null&&!claimedId.equals(id))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You can only perform this action as your own account.");
  User user=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in."));
  if(!"ACTIVE".equals(user.getStatus()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Account is not active.");
  if(requireComplete&&!user.isProfileComplete())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"PROFILE_INCOMPLETE: Complete your profile to start posting.");
  return user;
 }
}
