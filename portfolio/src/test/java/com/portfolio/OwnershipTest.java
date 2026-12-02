package com.portfolio;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.*;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.security.JwtService;
import com.portfolio.service.PortfolioService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class OwnershipTest {
  @Autowired MockMvc mvc; @Autowired UserRepo users; @Autowired PortfolioRepo portfolios; @Autowired SectionRepo sections;
  @Autowired PortfolioService ps; @Autowired JwtService jwt; @Autowired PasswordEncoder enc;
  User a, b; Portfolio pb; Section sb;
  @BeforeEach void setup() {
    sections.deleteAll(); portfolios.deleteAll(); users.deleteAll();
    a = mk("a@test.io", "Alice"); b = mk("b@test.io", "Bob"); pb = portfolios.findByOwnerId(b.id).orElseThrow();
    sb = new Section(); sb.portfolio = pb; sb.type = SectionType.SKILLS; sb.heading = "Java"; sb.body = "x"; sections.save(sb);
  }
  User mk(String e, String n) { User u = new User(); u.name = n; u.email = e; u.passwordHash = enc.encode("Passw0rd1"); users.save(u); ps.createFor(u); return u; }
  Cookie c(User u) { return new Cookie("token", jwt.create(u)); }

  @Test void unauthenticatedDashboardRedirectsToLogin() throws Exception { mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection()); }
  @Test void unauthenticatedApiReturns401() throws Exception { mvc.perform(get("/api/portfolios/mine")).andExpect(status().isUnauthorized()); }
  @Test void expiredTokenIsRejected() throws Exception { mvc.perform(get("/dashboard").cookie(new Cookie("token", jwt.create(a, -1000)))).andExpect(status().is3xxRedirection()); }
  @Test void userCannotDeleteAnotherUsersSection() throws Exception {
    mvc.perform(post("/dashboard/sections/" + sb.id + "/delete").cookie(c(a)).with(csrf())).andExpect(status().isNotFound());
    assertTrue(sections.existsById(sb.id));
  }
  @Test void userCannotEditAnotherUsersSection() throws Exception {
    mvc.perform(post("/dashboard/sections/" + sb.id).cookie(c(a)).with(csrf()).param("type", "SKILLS").param("heading", "hacked").param("body", "y")).andExpect(status().isNotFound());
    assertEquals("Java", sections.findById(sb.id).orElseThrow().heading);
  }
  @Test void unpublishedPortfolioIsNotPublic() throws Exception { mvc.perform(get("/portfolio/" + pb.slug)).andExpect(status().isNotFound()); }
  @Test void publishedPortfolioIsPublic() throws Exception { pb.published = true; portfolios.save(pb); mvc.perform(get("/portfolio/" + pb.slug)).andExpect(status().isOk()); }
  @Test void normalUserCannotOpenAdmin() throws Exception { mvc.perform(get("/admin").cookie(c(a))).andExpect(status().isForbidden()); }
}
