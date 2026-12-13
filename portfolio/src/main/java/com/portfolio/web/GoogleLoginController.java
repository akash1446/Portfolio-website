package com.portfolio.web;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.model.Role;
import com.portfolio.model.User;
import com.portfolio.repo.UserRepo;
import com.portfolio.security.JwtService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * "Continue with Google" (OAuth 2.0 authorization-code flow).
 *   GET /googlelogin           -> sends the browser to Google
 *   GET /googlelogin/callback  -> Google returns here with ?code=...&state=...
 * After a verified Google sign-in the same JWT cookie as before is issued, so the rest of the app is unchanged.
 */
@Controller
public class GoogleLoginController {
  private static final Logger log = LoggerFactory.getLogger(GoogleLoginController.class);
  private static final SecureRandom RNG = new SecureRandom();
  private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String STATE = "g_state", NONCE = "g_nonce";

  private final UserRepo users; private final JwtService jwt;
  @Value("${app.google.client-id:}") String clientId;
  @Value("${app.google.client-secret:}") String clientSecret;
  @Value("${app.google.auth-url:https://accounts.google.com/o/oauth2/v2/auth}") String authUrl;
  @Value("${app.google.token-url:https://oauth2.googleapis.com/token}") String tokenUrl;
  @Value("${app.google.token-info-url:https://oauth2.googleapis.com/tokeninfo}") String tokenInfoUrl;
  @Value("${app.base-url:http://localhost:8080}") String baseUrl;
  @Value("${app.admin.email:}") String adminEmail;
  @Value("${app.cookie-secure:false}") boolean secure;

  public GoogleLoginController(UserRepo u, JwtService j) { users = u; jwt = j; }

  /** Step 1: remember a random state + nonce in short-lived cookies, then send the user to Google. */
  @GetMapping("/googlelogin")
  void start(HttpServletResponse res) throws IOException {
    if (clientId.isBlank() || clientSecret.isBlank()) { res.sendRedirect("/login?google_unconfigured"); return; }
    String state = random(), nonce = random();
    res.addHeader(HttpHeaders.SET_COOKIE, tmpCookie(STATE, state, 600));
    res.addHeader(HttpHeaders.SET_COOKIE, tmpCookie(NONCE, nonce, 600));
    Map<String, String> q = new LinkedHashMap<>();
    q.put("client_id", clientId); q.put("redirect_uri", redirectUri()); q.put("response_type", "code");
    q.put("scope", "openid email profile"); q.put("state", state); q.put("nonce", nonce); q.put("prompt", "select_account");
    res.sendRedirect(authUrl + "?" + form(q));
  }

  /** Step 2: Google sends the user back here. Verify the ID token and sign in an existing user. */
  @GetMapping("/googlelogin/callback")
  void callback(@RequestParam(required = false) String code, @RequestParam(required = false) String state,
                @RequestParam(required = false) String error, HttpServletRequest req, HttpServletResponse res) throws IOException {
    String cState = cookie(req, STATE), cNonce = cookie(req, NONCE);
    res.addHeader(HttpHeaders.SET_COOKIE, tmpCookie(STATE, "", 0));     // one-time use
    res.addHeader(HttpHeaders.SET_COOKIE, tmpCookie(NONCE, "", 0));
    if (error != null || code == null || state == null || cState == null || cNonce == null || !same(state, cState)) { res.sendRedirect("/login?google_error"); return; }
    try {
      JsonNode c = idTokenClaims(code);
      String iss = c.path("iss").asText(""), email = c.path("email").asText("").trim().toLowerCase(), sub = c.path("sub").asText("");
      boolean ok = ("https://accounts.google.com".equals(iss) || "accounts.google.com".equals(iss))
          && clientId.equals(c.path("aud").asText(""))
          && c.path("exp").asLong(0) > System.currentTimeMillis() / 1000
          && same(c.path("nonce").asText(""), cNonce)
          && isEmailVerified(c.path("email_verified"))
          && !sub.isBlank() && !email.isBlank();
      if (!ok) { log.warn("Google login rejected: token claims did not validate"); res.sendRedirect("/login?google_error"); return; }

      User u = users.findByGoogleSub(sub).or(() -> users.findByEmailIgnoreCase(email)).orElse(null);
      if (u == null) {
        res.sendRedirect("/login?google_register_required"); return;
      }
      if (u.googleSub != null && !u.googleSub.equals(sub)) {
        log.warn("Google login rejected: email belongs to a different Google account");
        res.sendRedirect("/login?google_error"); return;
      }
      if (!u.enabled) { res.sendRedirect("/login?google_disabled"); return; }
      if (!adminEmail.isBlank() && email.equalsIgnoreCase(adminEmail) && u.role != Role.ADMIN) {
        u.role = Role.ADMIN;
        users.save(u);
      }
      res.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from("token", jwt.create(u)).httpOnly(true).secure(secure).sameSite("Lax").path("/").maxAge(Duration.ofSeconds(jwt.ttlSeconds())).build().toString());
      res.sendRedirect("/dashboard");
    } catch (Exception e) {
      log.warn("Google login failed: {}", e.toString());
      res.sendRedirect("/login?google_error");
    }
  }

  /** Exchanges the one-time code and asks Google's tokeninfo endpoint to verify the ID token. */
  private JsonNode idTokenClaims(String code) throws Exception {
    Map<String, String> f = new LinkedHashMap<>();
    f.put("code", code); f.put("client_id", clientId); f.put("client_secret", clientSecret); f.put("redirect_uri", redirectUri()); f.put("grant_type", "authorization_code");
    HttpRequest rq = HttpRequest.newBuilder(URI.create(tokenUrl)).timeout(Duration.ofSeconds(10))
        .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form(f))).build();
    HttpResponse<String> rs = HTTP.send(rq, HttpResponse.BodyHandlers.ofString());
    if (rs.statusCode() != 200) throw new IllegalStateException("token endpoint returned HTTP " + rs.statusCode());
    String idToken = JSON.readTree(rs.body()).path("id_token").asText("");
    if (idToken.isBlank()) throw new IllegalStateException("no id_token in response");
    String verifyUrl = tokenInfoUrl + "?id_token=" + URLEncoder.encode(idToken, StandardCharsets.UTF_8);
    HttpRequest verify = HttpRequest.newBuilder(URI.create(verifyUrl)).timeout(Duration.ofSeconds(10)).GET().build();
    HttpResponse<String> verified = HTTP.send(verify, HttpResponse.BodyHandlers.ofString());
    if (verified.statusCode() != 200) throw new IllegalStateException("Google ID token verification returned HTTP " + verified.statusCode());
    return JSON.readTree(verified.body());
  }

  private String redirectUri() { return baseUrl.replaceAll("/+$", "") + "/googlelogin/callback"; }
  private static boolean isEmailVerified(JsonNode value) { return value.asBoolean(false) || "true".equalsIgnoreCase(value.asText()); }
  private String tmpCookie(String name, String v, long age) {
    return ResponseCookie.from(name, v).httpOnly(true).secure(secure).sameSite("Lax").path("/googlelogin").maxAge(Duration.ofSeconds(age)).build().toString();
  }
  private static String cookie(HttpServletRequest r, String n) {
    if (r.getCookies() != null) for (Cookie c : r.getCookies()) if (n.equals(c.getName()) && !c.getValue().isEmpty()) return c.getValue();
    return null;
  }
  private static boolean same(String a, String b) { return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8)); }
  private static String random() { byte[] b = new byte[32]; RNG.nextBytes(b); return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
  private static String form(Map<String, String> m) {
    StringBuilder sb = new StringBuilder();
    m.forEach((k, v) -> { if (sb.length() > 0) sb.append('&'); sb.append(URLEncoder.encode(k, StandardCharsets.UTF_8)).append('=').append(URLEncoder.encode(v, StandardCharsets.UTF_8)); });
    return sb.toString();
  }
}
