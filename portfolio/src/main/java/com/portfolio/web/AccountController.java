package com.portfolio.web;
import com.portfolio.model.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
@Controller
public class AccountController {
  @GetMapping("/account") String account(@AuthenticationPrincipal User me, Model m) { m.addAttribute("me", me); return "account"; }
}
