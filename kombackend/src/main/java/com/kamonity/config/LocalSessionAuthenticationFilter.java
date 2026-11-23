package com.kamonity.config;

import com.kamonity.model.User;
import com.kamonity.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

public class LocalSessionAuthenticationFilter extends OncePerRequestFilter {
 private final AuthService auth;
 public LocalSessionAuthenticationFilter(AuthService auth){this.auth=auth;}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
  String header=request.getHeader("Authorization");
  if(header!=null&&header.startsWith("Bearer "))auth.resolve(header.substring(7)).ifPresent(user->{var token=new UsernamePasswordAuthenticationToken(user,null,List.of(new SimpleGrantedAuthority("ROLE_"+user.getRole())));token.setDetails(user);SecurityContextHolder.getContext().setAuthentication(token);});
  chain.doFilter(request,response);
 }
}
