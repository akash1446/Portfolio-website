package com.portfolio;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
/** With no GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET the app must fail safe, not redirect to Google. */
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class GoogleLoginUnconfiguredTest {
  @Autowired MockMvc mvc;
  @Test void googleLoginExplainsWhenNotConfigured() throws Exception {
    mvc.perform(get("/googlelogin")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?google_unconfigured"));
  }
}
