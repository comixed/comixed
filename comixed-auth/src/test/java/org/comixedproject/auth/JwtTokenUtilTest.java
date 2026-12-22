package org.comixedproject.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import org.comixedproject.model.user.ComiXedUser;
import org.comixedproject.repositories.users.ComiXedUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.userdetails.UserDetails;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JwtTokenUtilTest {
  private static final String TEST_EMAIL = "reader@comixedproject.org";
  private static final String OLD_DEFAULT_KEY = "comixed-secured-jwt-signing-key!";
  private static final String CONFIGURED_KEY = "a-unique-test-signing-key-of-at-least-32-bytes";

  @TempDir Path tempDir;

  @InjectMocks private JwtTokenUtil tokenUtil;
  @Mock private ComiXedUser user;
  @Mock private UserDetails userDetails;
  @Mock private ComiXedUserRepository userRepository;
  @Spy private ObjectMapper objectMapper = new ObjectMapper();

  private String token;

  @BeforeEach
  void setUp() {
    Mockito.when(userRepository.findByEmail(Mockito.anyString())).thenReturn(user);
    Mockito.when(user.getEmail()).thenReturn(TEST_EMAIL);
    Mockito.when(userDetails.getUsername()).thenReturn(TEST_EMAIL);

    tokenUtil.signingKey = "";
    tokenUtil.signingKeyFile = tempDir.resolve("jwt-signing.key").toString();
    tokenUtil.initializeSigningKey();
    this.token = tokenUtil.doGenerateToken(TEST_EMAIL);
  }

  @Test
  void generateToken() {
    final String result = tokenUtil.generateToken(user);

    assertNotNull(result);
    assertEquals(TEST_EMAIL, tokenUtil.getEmailFromToken(result));
  }

  @Test
  void validateToken_differentEmail() {
    assertFalse(
        tokenUtil.validateToken(tokenUtil.doGenerateToken(TEST_EMAIL.substring(1)), userDetails));
  }

  @Test
  void validateToken() {
    assertTrue(tokenUtil.validateToken(token, userDetails));
  }

  @Test
  void initializeSigningKey_generatesAndPersistsRandomKey() throws Exception {
    final Path keyFile = tempDir.resolve("jwt-signing.key");
    assertTrue(Files.exists(keyFile));
    assertEquals(tokenUtil.signingKey, Files.readString(keyFile).trim());
    assertTrue(JwtTokenUtil.isUsableKey(tokenUtil.signingKey));

    final JwtTokenUtil restarted = new JwtTokenUtil();
    restarted.signingKey = "";
    restarted.signingKeyFile = keyFile.toString();
    restarted.initializeSigningKey();
    assertEquals(tokenUtil.signingKey, restarted.signingKey);
  }

  @Test
  void initializeSigningKey_ignoresKnownDefaultKey() {
    final JwtTokenUtil util = new JwtTokenUtil();
    util.signingKey = OLD_DEFAULT_KEY;
    util.signingKeyFile = tempDir.resolve("other.key").toString();
    util.initializeSigningKey();
    assertNotEquals(OLD_DEFAULT_KEY, util.signingKey);
  }

  @Test
  void initializeSigningKey_ignoresShortKey() {
    final JwtTokenUtil util = new JwtTokenUtil();
    util.signingKey = "too-short-key";
    util.signingKeyFile = tempDir.resolve("other.key").toString();
    util.initializeSigningKey();
    assertNotEquals("too-short-key", util.signingKey);
  }

  @Test
  void initializeSigningKey_keepsConfiguredKey() {
    final JwtTokenUtil util = new JwtTokenUtil();
    util.signingKey = CONFIGURED_KEY;
    util.signingKeyFile = tempDir.resolve("unused.key").toString();
    util.initializeSigningKey();
    assertEquals(CONFIGURED_KEY, util.signingKey);
    assertFalse(Files.exists(tempDir.resolve("unused.key")));
  }

  @Test
  void initializeSigningKey_replacesUnusableKeyFile() throws Exception {
    final Path keyFile = tempDir.resolve("weak.key");
    Files.writeString(keyFile, OLD_DEFAULT_KEY);
    final JwtTokenUtil util = new JwtTokenUtil();
    util.signingKey = "";
    util.signingKeyFile = keyFile.toString();
    util.initializeSigningKey();
    assertNotEquals(OLD_DEFAULT_KEY, util.signingKey);
    assertEquals(util.signingKey, Files.readString(keyFile).trim());
  }

  @Test
  void tokenForgedWithOldDefaultKeyIsRejected() {
    final String forged =
        Jwts.builder()
            .json(new Jackson3JsonProcessor(objectMapper))
            .subject(TEST_EMAIL)
            .issuer(JwtTokenUtil.TOKEN_ISSUER)
            .expiration(new Date(System.currentTimeMillis() + 60_000))
            .signWith(Keys.hmacShaKeyFor(OLD_DEFAULT_KEY.getBytes(StandardCharsets.UTF_8)))
            .compact();
    assertThrows(Exception.class, () -> tokenUtil.validateToken(forged, userDetails));
  }

  @Test
  void tokenWithoutIssuerIsRejected() {
    final String noIssuer =
        Jwts.builder()
            .json(new Jackson3JsonProcessor(objectMapper))
            .subject(TEST_EMAIL)
            .expiration(new Date(System.currentTimeMillis() + 60_000))
            .signWith(Keys.hmacShaKeyFor(tokenUtil.signingKey.getBytes(StandardCharsets.UTF_8)))
            .compact();
    assertThrows(Exception.class, () -> tokenUtil.validateToken(noIssuer, userDetails));
  }
}
