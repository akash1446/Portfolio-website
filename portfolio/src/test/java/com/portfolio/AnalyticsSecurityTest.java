package com.portfolio;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.security.JwtService;
import com.portfolio.service.PortfolioService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class AnalyticsSecurityTest {
  static final String V = "0123456789abcdef0123456789abcdef", S = "fedcba9876543210fedcba9876543210";
  @Autowired MockMvc mvc; @Autowired UserRepo users; @Autowired PortfolioRepo portfolios; @Autowired SectionRepo sections; @Autowired ContactMessageRepo messages;
  @Autowired PageViewRepo views; @Autowired EventRepo events; @Autowired PortfolioVisitorRepo visitors; @Autowired ReportRepo reports;
  @Autowired PortfolioService ps; @Autowired JwtService jwt; @Autowired PasswordEncoder enc;
  User a, b; Portfolio pb;
  @BeforeEach void setup() { clean(); a = mk("a2@test.io", "Anna"); b = mk("b2@test.io", "Ben"); pb = portfolios.findByOwnerId(b.id).orElseThrow(); }
  @AfterEach void clean() { events.deleteAll(); views.deleteAll(); visitors.deleteAll(); messages.deleteAll(); reports.deleteAll(); sections.deleteAll(); portfolios.deleteAll(); users.deleteAll(); }
  User mk(String e, String n) { User u = new User(); u.name = n; u.email = e; u.passwordHash = enc.encode("Passw0rd1"); users.save(u); ps.createFor(u); return u; }
  Cookie c(User u) { return new Cookie("token", jwt.create(u)); }
  void publish() { pb.published = true; portfolios.save(pb); }
  String hit() { return "{\"slug\":\"" + pb.slug + "\",\"vid\":\"" + V + "\",\"sid\":\"" + S + "\"}"; }

  @Test void analyticsApiRequiresLogin() throws Exception { mvc.perform(get("/api/analytics")).andExpect(status().isUnauthorized()); }
  @Test void messagesPageRequiresLogin() throws Exception { mvc.perform(get("/dashboard/messages")).andExpect(status().is3xxRedirection()); }
  @Test void userCannotChangeAnotherUsersMessage() throws Exception {
    ContactMessage m = new ContactMessage(); m.portfolio = pb; m.name = "Visitor"; m.email = "v@x.io"; m.message = "Hello there friend"; messages.save(m);
    mvc.perform(post("/dashboard/messages/" + m.id + "/status").cookie(c(a)).with(csrf()).param("status", "READ")).andExpect(status().isNotFound());
    assertEquals(MessageStatus.UNREAD, messages.findById(m.id).orElseThrow().status);
  }
  @Test void trackingUnpublishedPortfolioIsRejected() throws Exception {
    mvc.perform(post("/t/hit").contentType(MediaType.APPLICATION_JSON).content(hit())).andExpect(status().isNotFound());
    assertEquals(0, views.count());
  }
  @Test void publishedVisitIsCountedAndOwnerSeesIt() throws Exception {
    publish();
    mvc.perform(post("/t/hit").contentType(MediaType.APPLICATION_JSON).content(hit())).andExpect(status().isOk());
    mvc.perform(get("/api/analytics?preset=7d").cookie(c(b))).andExpect(status().isOk()).andExpect(jsonPath("$.cards.pageViews").value(1)).andExpect(jsonPath("$.cards.unique").value(1));
    mvc.perform(get("/api/analytics?preset=7d").cookie(c(a))).andExpect(jsonPath("$.cards.pageViews").value(0));   // another user sees only their own data
  }
  @Test void ownersOwnVisitIsNotCounted() throws Exception {
    publish();
    mvc.perform(post("/t/hit").cookie(c(b)).contentType(MediaType.APPLICATION_JSON).content(hit())).andExpect(status().isNoContent());
    assertEquals(0, views.count());
  }
  @Test void validContactMessageIsStoredAndCounted() throws Exception {
    publish();
    mvc.perform(post("/portfolio/" + pb.slug + "/contact").with(csrf()).param("name", "Visitor").param("email", "v@x.io")
        .param("message", "Hello, I like your portfolio.").param("ts", String.valueOf(System.currentTimeMillis() - 5000)).param("vid", V).param("sid", S))
        .andExpect(status().is3xxRedirection());
    assertEquals(1, messages.count());
    assertEquals(1, events.findAll().stream().filter(e -> e.eventType == EventType.CONTACT_SUCCESS).count());
  }
  @Test void honeypotSubmissionIsNotStoredButCountedAsFailed() throws Exception {
    publish();
    mvc.perform(post("/portfolio/" + pb.slug + "/contact").with(csrf()).param("name", "Bot").param("email", "bot@x.io").param("message", "Buy cheap things now please")
        .param("website", "http://spam.example").param("ts", String.valueOf(System.currentTimeMillis() - 5000))).andExpect(status().is3xxRedirection());
    assertEquals(0, messages.count());
    assertEquals(1, events.findAll().stream().filter(e -> e.eventType == EventType.CONTACT_FAILED).count());
  }
  @Test void futuristicTemplateRendersFromOwnersSections() throws Exception {
    pb.template = "futuristic"; pb.githubUrl = "https://github.com/octocat"; publish();
    Section sk = new Section(); sk.portfolio = pb; sk.type = SectionType.SKILLS; sk.heading = "Skills"; sk.body = "Backend: Java, Spring Boot"; sections.save(sk);
    mvc.perform(get("/portfolio/" + pb.slug)).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("fx-hero")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Spring Boot"))).andExpect(content().string(org.hamcrest.Matchers.containsString("data-user=\"octocat\"")));
  }
}
