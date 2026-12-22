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

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import javax.crypto.SecretKey;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.user.ComiXedRole;
import org.comixedproject.model.user.ComiXedUser;
import org.comixedproject.repositories.users.ComiXedUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * <code>JwtTokenUtil</code> provides utility functions used by the authentication codebase.
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class JwtTokenUtil {
  private static final String ROLE_PREFIX = "ROLE_";
  static final String TOKEN_ISSUER = "http://www.comixedproject.org";
  static final int MINIMUM_KEY_LENGTH = 32;
  private static final SecureRandom RANDOM = new SecureRandom();

  /** Signing keys that have been published in the source code and must never be used. */
  static final Set<String> KNOWN_DEFAULT_KEYS =
      Set.of("comixed-secured-jwt-signing-key!", "comixed-project", "comixedproject");

  @Value("${comixed.auth.jwt-signing-key:}")
  String signingKey;

  @Value("${comixed.auth.jwt-signing-key-file:${user.home}/.comixed/jwt-signing.key}")
  String signingKeyFile;

  @Autowired private ComiXedUserRepository userRepository;
  @Autowired private ObjectMapper objectMapper;

  /**
   * Ensures a secret signing key is used. If no key is configured, or the configured key is a
   * publicly known default or too short, a random key is loaded from (or created in) the key file.
   */
  @PostConstruct
  void initializeSigningKey() {
    if (isUsableKey(this.signingKey)) return;
    if (this.signingKey != null && !this.signingKey.isBlank()) {
      log.warn(
          "Ignoring comixed.auth.jwt-signing-key: it is a publicly known default or shorter than {}"
              + " bytes",
          MINIMUM_KEY_LENGTH);
    }
    this.signingKey = loadOrCreateKey(Path.of(this.signingKeyFile));
  }

  static boolean isUsableKey(final String key) {
    return key != null
        && !KNOWN_DEFAULT_KEYS.contains(key)
        && key.getBytes(StandardCharsets.UTF_8).length >= MINIMUM_KEY_LENGTH;
  }

  static String loadOrCreateKey(final Path file) {
    try {
      if (Files.exists(file)) {
        final String key = Files.readString(file, StandardCharsets.UTF_8).trim();
        if (isUsableKey(key)) return key;
        log.warn("JWT signing key file {} does not contain a usable key; replacing it", file);
        Files.delete(file);
      }
      final byte[] bytes = new byte[48];
      RANDOM.nextBytes(bytes);
      final String key = Base64.getEncoder().encodeToString(bytes);
      if (file.getParent() != null) Files.createDirectories(file.getParent());
      if (!createPrivateFile(file)) return loadOrCreateKey(file);
      Files.writeString(file, key, StandardCharsets.UTF_8);
      log.info("Generated a new JWT signing key: {}", file);
      return key;
    } catch (IOException error) {
      throw new IllegalStateException("Unable to load or create JWT signing key: " + file, error);
    }
  }

  /**
   * Creates an empty file readable only by its owner where the file system supports it.
   *
   * @return false if the file already exists
   */
  private static boolean createPrivateFile(final Path file) throws IOException {
    try {
      Files.createFile(
          file, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
      return true;
    } catch (UnsupportedOperationException _) {
      return createPlainFile(file);
    } catch (FileAlreadyExistsException _) {
      return false;
    }
  }

  private static boolean createPlainFile(final Path file) throws IOException {
    try {
      Files.createFile(file);
      return true;
    } catch (FileAlreadyExistsException _) {
      return false;
    }
  }

  public String getEmailFromToken(String token) {
    return getClaimFromToken(token, Claims::getSubject);
  }

  public Date getExpirationDateFromToken(String token) {
    return getClaimFromToken(token, Claims::getExpiration);
  }

  public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
    final var claims = getAllClaimsFromToken(token);
    return claimsResolver.apply(claims);
  }

  private Claims getAllClaimsFromToken(String token) {
    SecretKey key = Keys.hmacShaKeyFor(this.signingKey.getBytes(StandardCharsets.UTF_8));
    return Jwts.parser()
        .json(new Jackson3JsonProcessor(this.objectMapper))
        .verifyWith(key)
        .requireIssuer(TOKEN_ISSUER)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  private Boolean isTokenExpired(String token) {
    final var expiration = getExpirationDateFromToken(token);
    return expiration.before(new Date());
  }

  public String generateToken(ComiXedUser user) {
    return doGenerateToken(user.getEmail());
  }

  String doGenerateToken(String email) {
    List<GrantedAuthority> authorities = new ArrayList<>();

    ComiXedUser user = this.userRepository.findByEmail(email);
    if (user != null) {
      for (ComiXedRole role : user.getRoles()) {
        authorities.add(new SimpleGrantedAuthority(ROLE_PREFIX + role.getName()));
      }
    }

    SecretKey key = Keys.hmacShaKeyFor(this.signingKey.getBytes(StandardCharsets.UTF_8));

    return Jwts.builder()
        .json(new Jackson3JsonProcessor(this.objectMapper))
        .subject(email)
        .claim("scopes", authorities)
        .issuer(TOKEN_ISSUER)
        .issuedAt(new Date(System.currentTimeMillis()))
        .expiration(new Date(System.currentTimeMillis() + (5 * 60 * 60) * 1000))
        .signWith(key) // Alg (HS256) is inferred automatically based on key length!
        .compact();
  }

  public Boolean validateToken(String token, UserDetails userDetails) {
    final String email = getEmailFromToken(token);
    return (email.equals(userDetails.getUsername()) && !isTokenExpired(token));
  }
}
