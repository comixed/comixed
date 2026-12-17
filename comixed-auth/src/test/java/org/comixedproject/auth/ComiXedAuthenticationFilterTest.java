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

import static org.comixedproject.auth.ComiXedAuthenticationFilter.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.core.authority.AuthorityUtils.createAuthorityList;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ComiXedAuthenticationFilterTest {
  private static final String TEST_EMAIL = "reader@comixedproject.org";
  private static final String TEST_PASSWORD = "test password";
  private static final String TEST_PASSWORD_HASH = "test password hash";
  private static final String TEST_AUTH_TOKEN =
      Base64.getEncoder()
          .encodeToString((TEST_EMAIL + ":" + TEST_PASSWORD).getBytes(StandardCharsets.UTF_8));
  private static final String TEST_TOKEN_AUTH_TOKEN = TOKEN_PREFIX + TEST_AUTH_TOKEN;
  private static final String TEST_BASIC_AUTH_HEADER = BASIC_PREFIX + TEST_AUTH_TOKEN;
  private static final String TEST_READER_USERNAME = "user";
  private static final String TEST_READER_PASSWORD = "reader password";
  private static final String TEST_READER_AUTH_TOKEN =
      Base64.getEncoder()
          .encodeToString(
              (TEST_READER_USERNAME + ":" + TEST_READER_PASSWORD).getBytes(StandardCharsets.UTF_8));

  @InjectMocks private ComiXedAuthenticationFilter authenticationFilter;
  @Mock private ComiXedUserDetailsService userDetailsService;
  @Mock private JwtTokenUtil jwtTokenUtil;
  @Mock private GenericUtilitiesAdaptor genericUtilitiesAdaptor;
  @Mock private HttpServletRequest request;
  @Mock private HttpServletResponse response;
  @Mock private FilterChain filterChain;
  @Mock private UserDetails userDetails;
  @Mock private SecurityContext securityContext;

  @BeforeEach
  void setUp() {
    when(userDetailsService.loadUserByUsername(anyString())).thenReturn(userDetails);
    when(userDetails.getPassword()).thenReturn(TEST_PASSWORD_HASH);
    doReturn(createAuthorityList("ROLE_READER")).when(userDetails).getAuthorities();

    SecurityContextHolder.setContext(securityContext);
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void doFilterInternal_basicAuthAuthenticatesUser() throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(TEST_BASIC_AUTH_HEADER);
    when(genericUtilitiesAdaptor.createHash(any(byte[].class))).thenReturn(TEST_PASSWORD_HASH);

    authenticationFilter.doFilterInternal(request, response, filterChain);

    ArgumentCaptor<UsernamePasswordAuthenticationToken> authenticationCaptor =
        ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);

    verify(securityContext).setAuthentication(authenticationCaptor.capture());

    Authentication authentication = authenticationCaptor.getValue();

    assertNotNull(authentication);
    assertSame(userDetails, authentication.getPrincipal());
    assertTrue(authentication.isAuthenticated());
    assertTrue(
        authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_READER")));

    verify(genericUtilitiesAdaptor).createHash(TEST_PASSWORD.getBytes());
    verify(userDetailsService).loadUserByUsername(TEST_EMAIL);
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_basicAuthWithInvalidPasswordDoesNotAuthenticateUser()
      throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(TEST_BASIC_AUTH_HEADER);
    when(genericUtilitiesAdaptor.createHash(any(byte[].class)))
        .thenReturn("incorrect password hash");

    authenticationFilter.doFilterInternal(request, response, filterChain);

    verify(securityContext, never()).setAuthentication(any());
    verify(userDetailsService).loadUserByUsername(TEST_EMAIL);
    verify(jwtTokenUtil, never()).validateToken(any(), any(UserDetails.class));
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_basicAuthWithSpecialUserUsernameDoesNotAuthenticateUser()
      throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(BASIC_PREFIX + TEST_READER_AUTH_TOKEN);

    authenticationFilter.doFilterInternal(request, response, filterChain);

    verifyNoInteractions(userDetailsService);
    verifyNoInteractions(genericUtilitiesAdaptor);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternalExceptionOnEmailFromToken() throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(TEST_TOKEN_AUTH_TOKEN);
    when(jwtTokenUtil.getEmailFromToken(anyString())).thenThrow(RuntimeException.class);

    authenticationFilter.doFilterInternal(request, response, filterChain);

    verify(jwtTokenUtil).getEmailFromToken(TEST_AUTH_TOKEN);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_tokenReceived() throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(TEST_TOKEN_AUTH_TOKEN);
    when(jwtTokenUtil.getEmailFromToken(anyString())).thenReturn(TEST_EMAIL);
    when(jwtTokenUtil.validateToken(anyString(), any(UserDetails.class))).thenReturn(true);

    authenticationFilter.doFilterInternal(request, response, filterChain);

    ArgumentCaptor<UsernamePasswordAuthenticationToken> authenticationCaptor =
        ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);

    verify(securityContext).setAuthentication(authenticationCaptor.capture());

    assertNotNull(authenticationCaptor.getValue());
    assertSame(userDetails, authenticationCaptor.getValue().getPrincipal());

    verify(jwtTokenUtil).getEmailFromToken(TEST_AUTH_TOKEN);
    verify(jwtTokenUtil).validateToken(TEST_AUTH_TOKEN, userDetails);
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_invalidTokenReceived() throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(TEST_TOKEN_AUTH_TOKEN);
    when(jwtTokenUtil.getEmailFromToken(anyString())).thenReturn(TEST_EMAIL);
    when(jwtTokenUtil.validateToken(anyString(), any(UserDetails.class))).thenReturn(false);

    authenticationFilter.doFilterInternal(request, response, filterChain);

    verify(jwtTokenUtil).getEmailFromToken(TEST_AUTH_TOKEN);
    verify(jwtTokenUtil).validateToken(TEST_AUTH_TOKEN, userDetails);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_basicAuthWithMalformedBase64() throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(BASIC_PREFIX + "not-valid-base64!");

    assertDoesNotThrow(() -> authenticationFilter.doFilterInternal(request, response, filterChain));

    verifyNoInteractions(userDetailsService);
    verifyNoInteractions(genericUtilitiesAdaptor);
    verifyNoInteractions(jwtTokenUtil);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_basicAuthWithoutSeparator() throws ServletException, IOException {
    String credentials =
        Base64.getEncoder().encodeToString(TEST_EMAIL.getBytes(StandardCharsets.UTF_8));

    when(request.getHeader(HEADER_STRING)).thenReturn(BASIC_PREFIX + credentials);

    assertDoesNotThrow(() -> authenticationFilter.doFilterInternal(request, response, filterChain));

    verifyNoInteractions(userDetailsService);
    verifyNoInteractions(genericUtilitiesAdaptor);
    verifyNoInteractions(jwtTokenUtil);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_basicAuthWithEmptyPassword() throws ServletException, IOException {
    String credentials =
        Base64.getEncoder().encodeToString((TEST_EMAIL + ":").getBytes(StandardCharsets.UTF_8));

    when(request.getHeader(HEADER_STRING)).thenReturn(BASIC_PREFIX + credentials);

    authenticationFilter.doFilterInternal(request, response, filterChain);

    verifyNoInteractions(genericUtilitiesAdaptor);
    verifyNoInteractions(userDetailsService);
    verifyNoInteractions(jwtTokenUtil);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_basicAuthWithEmptyUsername() throws ServletException, IOException {
    String credentials =
        Base64.getEncoder().encodeToString((":" + TEST_PASSWORD).getBytes(StandardCharsets.UTF_8));

    when(request.getHeader(HEADER_STRING)).thenReturn(BASIC_PREFIX + credentials);

    authenticationFilter.doFilterInternal(request, response, filterChain);

    verifyNoInteractions(genericUtilitiesAdaptor);
    verifyNoInteractions(userDetailsService);
    verifyNoInteractions(jwtTokenUtil);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_basicAuthWithUnknownUsername() throws ServletException, IOException {
    when(request.getHeader(HEADER_STRING)).thenReturn(TEST_BASIC_AUTH_HEADER);
    when(genericUtilitiesAdaptor.createHash(any(byte[].class))).thenReturn(TEST_PASSWORD_HASH);
    when(userDetailsService.loadUserByUsername(TEST_EMAIL))
        .thenThrow(new UsernameNotFoundException("User not found"));

    assertDoesNotThrow(() -> authenticationFilter.doFilterInternal(request, response, filterChain));

    verify(userDetailsService).loadUserByUsername(TEST_EMAIL);
    verify(securityContext, never()).setAuthentication(any());
    verify(filterChain).doFilter(request, response);
  }
}
