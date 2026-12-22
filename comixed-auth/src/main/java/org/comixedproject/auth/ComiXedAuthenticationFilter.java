/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2018, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * <code>ComiXedAuthenticationFilter</code> authenticates the user request.
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class ComiXedAuthenticationFilter extends OncePerRequestFilter {
  static final String HEADER_STRING = "Authorization";
  static final String TOKEN_PREFIX = "Bearer ";
  public static final String BASIC_PREFIX = "Basic ";
  public static final String USER_PREFIX = "user";

  @Autowired private ComiXedUserDetailsService userDetailsService;
  @Autowired private JwtTokenUtil jwtTokenUtil;
  @Autowired private GenericUtilitiesAdaptor genericUtilitiesAdaptor;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String header = request.getHeader(HEADER_STRING);

    if (SecurityContextHolder.getContext().getAuthentication() == null) {
      if (header != null && header.startsWith(TOKEN_PREFIX)) {
        authenticateBearerToken(header.substring(TOKEN_PREFIX.length()).trim(), request);
      } else if (header != null && header.startsWith(BASIC_PREFIX)) {
        authenticateBasicCredentials(header.substring(BASIC_PREFIX.length()).trim(), request);
      } else {
        log.trace("couldn't find bearer string, will ignore the header");
      }
    }

    filterChain.doFilter(request, response);
  }

  private void authenticateBasicCredentials(String encodedCredentials, HttpServletRequest request) {
    final String credentials;

    try {
      credentials =
          new String(Base64.getDecoder().decode(encodedCredentials), StandardCharsets.UTF_8);
    } catch (IllegalArgumentException error) {
      log.trace("Unable to decode Basic authentication credentials", error);
      return;
    }

    int separator = credentials.indexOf(':');
    if (separator <= 0 || separator == credentials.length() - 1) {
      log.trace("Basic authentication credentials are incomplete");
      return;
    }

    String username = credentials.substring(0, separator);
    String password = credentials.substring(separator + 1);

    if (USER_PREFIX.equals(username)) {
      return;
    }

    String passwordHash =
        this.genericUtilitiesAdaptor.createHash(password.getBytes(StandardCharsets.UTF_8));

    try {
      var userDetails = this.userDetailsService.loadUserByUsername(username);

      if (userDetails.getPassword().equals(passwordHash)) {
        setAuthentication(userDetails, username, request);
      }
    } catch (UsernameNotFoundException error) {
      log.trace("Unable to authenticate unknown user: {}", username);
    }
  }

  private void authenticateBearerToken(String authToken, HttpServletRequest request) {
    final String username;

    try {
      username = this.jwtTokenUtil.getEmailFromToken(authToken);
    } catch (Exception error) {
      log.trace("Unable to extract username from auth token", error);
      return;
    }

    if (!StringUtils.hasLength(username)) {
      return;
    }

    try {
      var userDetails = this.userDetailsService.loadUserByUsername(username);

      if (this.jwtTokenUtil.validateToken(authToken, userDetails).booleanValue()) {
        setAuthentication(userDetails, username, request);
      }
    } catch (UsernameNotFoundException error) {
      log.trace("Unable to authenticate unknown user: {}", username);
    }
  }

  private void setAuthentication(
      org.springframework.security.core.userdetails.UserDetails userDetails,
      String username,
      HttpServletRequest request) {
    var authentication =
        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
    log.trace("authenticated user " + username + ", setting security context");
    SecurityContextHolder.getContext().setAuthentication(authentication);
  }
}
