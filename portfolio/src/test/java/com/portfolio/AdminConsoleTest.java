package com.portfolio;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.security.JwtService;
import com.portfolio.service.PortfolioService;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
/** The admin console: login protection, CRUD, validation, ownership, resume upload and the public pages. */
@SpringBootTest(properties = {"app.google.client-id=", "app.google.client-secret="}) @AutoConfigureMockMvc @ActiveProfiles("test")
class AdminConsoleTest {
  @Autowired MockMvc mvc; @Autowired UserRepo users; @Autowired PortfolioRepo portfolios; @Autowired PortfolioService ps; @Autowired JwtService jwt; @Autowired PasswordEncoder enc;
  @Autowired EducationRepo education; @Autowired CertificateRepo certs; @Autowired ResumeRepo resumes; @Autowired ProjectRepo projects; @Autowired SkillRepo skills; @Autowired ExperienceRepo experience;
  User a, b; Portfolio pa;
  static final String EDU = "{\"institution\":\"BIET\",\"degree\":\"B.Tech\",\"specialization\":\"CSE\",\"startYear\":2022,\"endYear\":2025,\"grade\":\"CGPA 7.89\",\"description\":\"Final year project: portfolio\"}";

  @BeforeEach void setup() { a = mk("console-a@test.io", "Alice"); b = mk("console-b@test.io", "Bob"); pa = portfolios.findByOwnerId(a.id).orElseThrow(); }
  @AfterEach void cleanup() {
    for (User u : new User[]{a, b}) {
      portfolios.findByOwnerId(u.id).ifPresent(p -> {
        certs.findAll().stream().filter(c -> c.portfolio.id.equals(p.id)).forEach(certs::delete);
        education.findByPortfolioIdOrderByStartYearDescIdDesc(p.id).forEach(education::delete);
        resumes.findByPortfolioId(p.id).ifPresent(resumes::delete);
        projects.findByPortfolioIdOrderByIdAsc(p.id).forEach(projects::delete);
        skills.findByPortfolioIdOrderByCategoryAscIdAsc(p.id).forEach(skills::delete);
        experience.findByPortfolioIdOrderByStartDateDescIdDesc(p.id).forEach(experience::delete);
        portfolios.delete(p);
      });
      users.deleteById(u.id);
    }
  }
  User mk(String e, String n) { User u = new User(); u.name = n; u.email = e; u.passwordHash = enc.encode("Passw0rd1"); users.save(u); ps.createFor(u); return u; }
  Cookie c(User u) { return new Cookie("token", jwt.create(u)); }
  static byte[] pdf() { return "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF".getBytes(StandardCharsets.ISO_8859_1); }

  @Test void adminApiAndPagesRequireSignIn() throws Exception {
    mvc.perform(get("/api/admin/education")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/admin/overview")).andExpect(status().isUnauthorized());
    mvc.perform(get("/console")).andExpect(status().is3xxRedirection());
    mvc.perform(get("/console/resume")).andExpect(status().is3xxRedirection());
  }
  @Test void staticAssetsCanBeCachedByBrowsers() throws Exception {
    mvc.perform(get("/css/app.css")).andExpect(status().isOk())
        .andExpect(header().string("Cache-Control", containsString("max-age=86400")))
        .andExpect(header().string("Cache-Control", containsString("public")))
        .andExpect(header().string("Cache-Control", containsString("must-revalidate")));
  }
  @Test void everyConsolePageRenders() throws Exception {
    for (String p : new String[]{"", "/analytics", "/education", "/resume", "/profile-views", "/projects", "/skills", "/experience", "/messages", "/settings"})
      mvc.perform(get("/console" + p).cookie(c(a))).andExpect(status().isOk()).andExpect(content().string(containsString("Admin Console")));
  }
  @Test void writesWithoutCsrfTokenAreRejected() throws Exception {
    mvc.perform(post("/api/admin/education").cookie(c(a)).contentType(MediaType.APPLICATION_JSON).content(EDU)).andExpect(status().isForbidden());
  }
  @Test void educationCrudWorksAndIsValidated() throws Exception {
    mvc.perform(post("/api/admin/education").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU)).andExpect(status().isCreated()).andExpect(jsonPath("$.institution").value("BIET"));
    long id = education.findByPortfolioIdOrderByStartYearDescIdDesc(pa.id).get(0).id;
    mvc.perform(get("/api/admin/education").cookie(c(a))).andExpect(status().isOk()).andExpect(jsonPath("$[0].degree").value("B.Tech"));
    mvc.perform(put("/api/admin/education/" + id).cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU.replace("7.89", "8.1"))).andExpect(status().isOk()).andExpect(jsonPath("$.grade").value("CGPA 8.1"));
    mvc.perform(post("/api/admin/education").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU.replace("BIET", ""))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
    mvc.perform(post("/api/admin/education").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU.replace("2025", "2020"))).andExpect(status().isBadRequest());
    mvc.perform(delete("/api/admin/education/" + id).cookie(c(a)).with(csrf())).andExpect(status().isNoContent());
    assertFalse(education.existsById(id));
  }
  @Test void userCannotTouchAnotherUsersRecords() throws Exception {
    mvc.perform(post("/api/admin/education").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU)).andExpect(status().isCreated());
    long id = education.findByPortfolioIdOrderByStartYearDescIdDesc(pa.id).get(0).id;
    mvc.perform(put("/api/admin/education/" + id).cookie(c(b)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU)).andExpect(status().isNotFound());
    mvc.perform(delete("/api/admin/education/" + id).cookie(c(b)).with(csrf())).andExpect(status().isNotFound());
    mvc.perform(get("/api/admin/education/" + id + "/certificate").cookie(c(b))).andExpect(status().isNotFound());
    mvc.perform(get("/api/admin/education").cookie(c(b))).andExpect(jsonPath("$.length()").value(0));
    assertTrue(education.existsById(id));
  }
  @Test void projectsSkillsAndExperienceCrud() throws Exception {
    mvc.perform(post("/api/admin/projects").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"WeatherNow\",\"techStack\":\"React, CSS\",\"liveUrl\":\"https://x.vercel.app\"}")).andExpect(status().isCreated());
    mvc.perform(post("/api/admin/projects").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Bad\",\"liveUrl\":\"javascript:alert(1)\"}")).andExpect(status().isBadRequest());
    mvc.perform(post("/api/admin/skills").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Java\",\"category\":\"Backend\",\"level\":4}")).andExpect(status().isCreated());
    mvc.perform(post("/api/admin/skills").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Java\",\"category\":\"Backend\",\"level\":9}")).andExpect(status().isBadRequest());
    mvc.perform(post("/api/admin/experience").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"company\":\"Acme\",\"role\":\"Intern\",\"startDate\":\"2025-01-01\",\"current\":true}")).andExpect(status().isCreated());
    mvc.perform(post("/api/admin/experience").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"company\":\"Acme\",\"role\":\"Intern\",\"startDate\":\"2025-01-01\",\"current\":false}")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/admin/overview").cookie(c(a))).andExpect(status().isOk()).andExpect(jsonPath("$.cards.projects").value(1)).andExpect(jsonPath("$.cards.skills").value(1));
  }
  @Test void resumeUploadReplaceDownloadAndDelete() throws Exception {
    mvc.perform(multipart("/api/admin/resume").file(new MockMultipartFile("file", "cv.pdf", "application/pdf", "not a pdf".getBytes())).cookie(c(a)).with(csrf())).andExpect(status().isBadRequest());
    mvc.perform(multipart("/api/admin/resume").file(new MockMultipartFile("file", "My Resume.pdf", "application/pdf", pdf())).cookie(c(a)).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
    mvc.perform(multipart("/api/admin/resume").file(new MockMultipartFile("file", "My Resume v2.pdf", "application/pdf", pdf())).cookie(c(a)).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));
    mvc.perform(get("/api/admin/resume").cookie(c(a))).andExpect(jsonPath("$.exists").value(true)).andExpect(jsonPath("$.fileName").value("My Resume v2.pdf"));
    mvc.perform(get("/portfolio/" + pa.slug + "/resume")).andExpect(status().isNotFound());           // not published yet
    pa.published = true; portfolios.save(pa);
    mvc.perform(get("/portfolio/" + pa.slug + "/resume")).andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
    mvc.perform(delete("/api/admin/resume").cookie(c(a)).with(csrf())).andExpect(status().isNoContent());
    mvc.perform(get("/api/admin/resume").cookie(c(a))).andExpect(jsonPath("$.exists").value(false));
    mvc.perform(get("/portfolio/" + pa.slug + "/resume")).andExpect(status().isNotFound());
  }
  @Test void certificateUploadAcceptsPdfAndRejectsOtherFiles() throws Exception {
    mvc.perform(post("/api/admin/education").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU)).andExpect(status().isCreated());
    long id = education.findByPortfolioIdOrderByStartYearDescIdDesc(pa.id).get(0).id;
    mvc.perform(multipart("/api/admin/education/" + id + "/certificate").file(new MockMultipartFile("file", "x.exe", "application/octet-stream", "MZ....".getBytes())).cookie(c(a)).with(csrf())).andExpect(status().isBadRequest());
    mvc.perform(multipart("/api/admin/education/" + id + "/certificate").file(new MockMultipartFile("file", "cert.pdf", "application/pdf", pdf())).cookie(c(a)).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.certificate.contentType").value("application/pdf"));
    mvc.perform(get("/api/admin/education/" + id + "/certificate").cookie(c(a))).andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
    mvc.perform(delete("/api/admin/education/" + id).cookie(c(a)).with(csrf())).andExpect(status().isNoContent());   // certificate is removed with its record
    assertEquals(0, certs.findAll().stream().filter(x -> x.portfolio.id.equals(pa.id)).count());
  }
  @Test void publicPortfolioShowsTimelineAndDownloadButton() throws Exception {
    mvc.perform(post("/api/admin/education").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(EDU)).andExpect(status().isCreated());
    mvc.perform(multipart("/api/admin/resume").file(new MockMultipartFile("file", "cv.pdf", "application/pdf", pdf())).cookie(c(a)).with(csrf())).andExpect(status().isOk());
    pa.published = true; portfolios.save(pa);
    for (String tpl : new String[]{"macos", "futuristic"}) {
      pa.template = tpl; portfolios.save(pa);
      mvc.perform(get("/portfolio/" + pa.slug)).andExpect(status().isOk()).andExpect(content().string(containsString("BIET"))).andExpect(content().string(containsString("/portfolio/" + pa.slug + "/resume")));
    }
  }
  @Test void templateGalleryListsAndSavesEverySupportedTheme() throws Exception {
    mvc.perform(get("/templates").cookie(c(a))).andExpect(status().isOk())
        .andExpect(content().string(containsString("templateSearch")))
        .andExpect(content().string(containsString("Photography Studio")))
        .andExpect(content().string(containsString("Student &amp; Graduate")));
    for (String tpl : new String[]{"modern", "minimal", "macos", "glass", "creative", "corporate", "futuristic", "editorial", "developer", "elegant", "tech-startup", "photography", "student", "food-bistro", "food-cafe", "food-chef", "food-portfolio"}) {
      mvc.perform(post("/templates/select").cookie(c(a)).with(csrf()).param("template", tpl))
          .andExpect(status().is3xxRedirection());
      assertEquals(tpl, portfolios.findByOwnerId(a.id).orElseThrow().template);
    }
  }
  @Test void settingsCanBeSavedAndSlugClashIsReported() throws Exception {
    String body = "{\"accountName\":\"Alice A\",\"title\":\"Alice\",\"slug\":\"" + pa.slug + "\",\"headline\":\"Dev\",\"summary\":\"Hi\",\"photoUrl\":\"\",\"resumeUrl\":\"\",\"contactEmail\":\"\",\"linkedinUrl\":\"\",\"githubUrl\":\"https://github.com/akash1446\",\"template\":\"futuristic\",\"published\":true}";
    mvc.perform(put("/api/admin/settings").cookie(c(a)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.published").value(true));
    Portfolio pb = portfolios.findByOwnerId(b.id).orElseThrow();
    mvc.perform(put("/api/admin/settings").cookie(c(b)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body.replace("\"title\":\"Alice\"", "\"title\":\"Bob\""))).andExpect(status().isConflict());
    assertNotEquals(pa.slug, portfolios.findByOwnerId(b.id).orElseThrow().slug);
  }
}
