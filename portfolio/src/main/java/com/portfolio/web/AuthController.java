package com.portfolio.web;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
/** Sign-in is Google-only (see GoogleLoginController). This controller keeps the login page, the /register shortcut and logout. */
@Controller
public class AuthController {
  @Value("${app.cookie-secure:false}") boolean secure;
  @GetMapping("/login") String loginPage() { return "login"; }
  @GetMapping("/register") String registerPage() { return "redirect:/googlelogin"; }
  @PostMapping("/logout") String logout(HttpServletResponse res) {
    res.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from("token", "").httpOnly(true).secure(secure).sameSite("Lax").path("/").maxAge(Duration.ZERO).build().toString());
    return "redirect:/";
  }
}
