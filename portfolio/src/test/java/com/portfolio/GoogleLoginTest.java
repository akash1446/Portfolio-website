package com.portfolio;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.service.PortfolioService;
import com.sun.net.httpserver.HttpServer;
import jakarta.servlet.http.Cookie;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Runs the Google flow offline using a local token endpoint and token-verification endpoint. */
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class GoogleLoginTest {
  static volatile String claimsJson = "{}";
  static volatile int tokenInfoStatus = 200;
  static HttpServer google;
  static {
    try {
      google = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      google.createContext("/token", ex -> {
        String idToken = b64("{\"alg\":\"none\"}") + "." + b64(claimsJson) + ".sig";
        byte[] body = ("{\"id_token\":\"" + idToken + "\"}").getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(200, body.length);
        ex.getResponseBody().write(body); ex.close();
      });
      google.createContext("/tokeninfo", ex -> {
        byte[] body = claimsJson.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(tokenInfoStatus, body.length);
        ex.getResponseBody().write(body); ex.close();
      });
      google.start();
    } catch (Exception e) { throw new ExceptionInInitializerError(e); }
  }
  @DynamicPropertySource static void props(DynamicPropertyRegistry r) {
    r.add("app.google.client-id", () -> "test-client");
    r.add("app.google.client-secret", () -> "test-secret");
    r.add("app.google.token-url", () -> "http://127.0.0.1:" + google.getAddress().getPort() + "/token");
    r.add("app.google.token-info-url", () -> "http://127.0.0.1:" + google.getAddress().getPort() + "/tokeninfo");
    r.add("app.base-url", () -> "http://localhost:8080");
  }

  @Autowired MockMvc mvc; @Autowired UserRepo users; @Autowired PortfolioRepo portfolios; @Autowired PortfolioService ps;
  record Start(String state, String nonce) {}

  @BeforeEach @AfterEach void clean() { tokenInfoStatus = 200; portfolios.deleteAll(); users.deleteAll(); }

  static String b64(String s) { return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
  static String claims(String nonce, String email, boolean verified, String aud) {
    return "{\"iss\":\"https://accounts.google.com\",\"aud\":\"" + aud + "\",\"exp\":" + (System.currentTimeMillis() / 1000 + 3600)
        + ",\"sub\":\"sub-123\",\"email\":\"" + email + "\",\"email_verified\":" + verified + ",\"nonce\":\"" + nonce + "\"}";
  }
  static String cookieValue(MvcResult r, String name) {
    for (String h : r.getResponse().getHeaders("Set-Cookie")) if (h.startsWith(name + "=")) return h.substring(name.length() + 1).split(";")[0];
    return null;
  }
  Start start() throws Exception {
    MvcResult r = mvc.perform(get("/googlelogin")).andExpect(status().is3xxRedirection()).andReturn();
    return new Start(cookieValue(r, "g_state"), cookieValue(r, "g_nonce"));
  }
  MvcResult callback(Start s, String stateParam) throws Exception {
    return mvc.perform(get("/googlelogin/callback").param("code", "abc").param("state", stateParam)
        .cookie(new Cookie("g_state", s.state()), new Cookie("g_nonce", s.nonce()))).andReturn();
  }
  void assertRejected(MvcResult r, String url) {
    assertEquals(url, r.getResponse().getRedirectedUrl());
    String t = cookieValue(r, "token"); assertTrue(t == null || t.isEmpty());
  }

  @Test void startRedirectsToGoogleWithStateAndNonce() throws Exception {
    MvcResult r = mvc.perform(get("/googlelogin")).andExpect(status().is3xxRedirection()).andReturn();
    String url = r.getResponse().getRedirectedUrl();
    assertTrue(url.startsWith("https://accounts.google.com/o/oauth2/v2/auth?"));
    assertTrue(url.contains("client_id=test-client") && url.contains("response_type=code") && url.contains("scope=openid+email+profile"));
    assertTrue(url.contains("redirect_uri=http%3A%2F%2Flocalhost%3A8080%2Fgooglelogin%2Fcallback"));
    String state = cookieValue(r, "g_state"), nonce = cookieValue(r, "g_nonce");
    assertNotNull(state); assertNotNull(nonce);
    assertTrue(url.contains("state=" + state) && url.contains("nonce=" + nonce));
    assertTrue(r.getResponse().getHeaders("Set-Cookie").stream().allMatch(h -> h.contains("HttpOnly")));
  }
  @Test void unknownGoogleUserIsAskedToRegisterWithoutCreatingAnAccount() throws Exception {
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", true, "test-client");
    MvcResult r = callback(s, s.state());
    assertRejected(r, "/login?google_register_required");
    assertEquals(0, users.count()); assertEquals(0, portfolios.count());
  }
  @Test void existingAccountLogsInWithoutLinkingOrChangingItsData() throws Exception {
    User old = new User(); old.name = "Old Name"; old.email = "new.user@gmail.com"; old.passwordHash = "x"; users.save(old);
    var portfolio = ps.createFor(old); portfolio.title = "Existing Portfolio"; portfolios.save(portfolio);
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", true, "test-client");
    MvcResult r = callback(s, s.state());
    assertEquals("/dashboard", r.getResponse().getRedirectedUrl());
    assertFalse(cookieValue(r, "token") == null || cookieValue(r, "token").isEmpty());
    User existing = users.findById(old.id).orElseThrow();
    assertEquals(1, users.count()); assertEquals("Old Name", existing.name); assertNull(existing.googleSub);
    assertEquals("Existing Portfolio", portfolios.findByOwnerId(old.id).orElseThrow().title);
    mvc.perform(get("/dashboard").cookie(new Cookie("token", cookieValue(r, "token")))).andExpect(status().isOk());
  }
  @Test void emailAlreadyLinkedToAnotherGoogleAccountIsRejected() throws Exception {
    User old = new User(); old.name = "Old Name"; old.email = "new.user@gmail.com"; old.passwordHash = "x"; old.googleSub = "different-sub"; users.save(old);
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", true, "test-client");
    assertRejected(callback(s, s.state()), "/login?google_error");
    assertEquals(1, users.count()); assertEquals("different-sub", users.findById(old.id).orElseThrow().googleSub);
  }
  @Test void unverifiedEmailIsRejected() throws Exception {
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", false, "test-client");
    assertRejected(callback(s, s.state()), "/login?google_error"); assertEquals(0, users.count());
  }
  @Test void tokenForAnotherAppIsRejected() throws Exception {
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", true, "someone-elses-client");
    assertRejected(callback(s, s.state()), "/login?google_error"); assertEquals(0, users.count());
  }
  @Test void wrongNonceIsRejected() throws Exception {
    Start s = start(); claimsJson = claims("other-nonce", "new.user@gmail.com", true, "test-client");
    assertRejected(callback(s, s.state()), "/login?google_error"); assertEquals(0, users.count());
  }
  @Test void tamperedStateIsRejected() throws Exception {
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", true, "test-client");
    assertRejected(callback(s, "tampered"), "/login?google_error"); assertEquals(0, users.count());
  }
  @Test void callbackWithoutStartCookiesIsRejected() throws Exception {
    MvcResult r = mvc.perform(get("/googlelogin/callback").param("code", "abc").param("state", "x")).andReturn();
    assertRejected(r, "/login?google_error");
  }
  @Test void disabledUserIsRejected() throws Exception {
    User u = new User(); u.name = "Off"; u.email = "new.user@gmail.com"; u.passwordHash = "x"; u.enabled = false; users.save(u); ps.createFor(u);
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", true, "test-client");
    assertRejected(callback(s, s.state()), "/login?google_disabled");
  }
  @Test void loginPageOffersGoogle() throws Exception {
    mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("/googlelogin")));
  }
  @Test void loginPageExplainsRegistrationIsRequired() throws Exception {
    mvc.perform(get("/login?google_register_required")).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("No account found. Please register first.")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/register\"")));
  }
  @Test void googleRejectsIdTokenWhenGoogleVerificationFails() throws Exception {
    Start s = start(); claimsJson = claims(s.nonce(), "new.user@gmail.com", true, "test-client"); tokenInfoStatus = 400;
    assertRejected(callback(s, s.state()), "/login?google_error");
    assertEquals(0, users.count());
  }
  @Test void landingButtonHasGoogleIcon() throws Exception {
    mvc.perform(get("/")).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Continue with Google")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("#EA4335")));
  }
  @Test void registerShortcutGoesToGoogle() throws Exception {
    mvc.perform(get("/register")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/googlelogin"));
  }
}
