package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.service.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
/** Public contact form. Every attempt is counted as CONTACT_SUCCESS or CONTACT_FAILED; only valid messages are stored. */
@Controller
public class ContactController {
  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
  private final PortfolioRepo portfolios; private final ContactMessageRepo messages; private final AnalyticsService analytics; private final RateLimiter limiter;
  public ContactController(PortfolioRepo p, ContactMessageRepo m, AnalyticsService a, RateLimiter l) { portfolios = p; messages = m; analytics = a; limiter = l; }

  @PostMapping("/portfolio/{slug}/contact")
  String send(@PathVariable String slug, @RequestParam(defaultValue = "") String name, @RequestParam(defaultValue = "") String email,
              @RequestParam(defaultValue = "") String message, @RequestParam(defaultValue = "") String website, @RequestParam(defaultValue = "0") long ts,
              @RequestParam(defaultValue = "") String vid, @RequestParam(defaultValue = "") String sid, HttpServletRequest req, RedirectAttributes ra) {
    Portfolio p = portfolios.findBySlugAndPublishedTrue(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    String nm = name.replaceAll("\\p{Cntrl}", "").trim(), em = email.trim(), msg = message.replaceAll("[\\p{Cntrl}&&[^\\n\\r\\t]]", "").trim();
    long age = System.currentTimeMillis() - ts;
    String fail = null, shown = null;
    if (!website.isBlank() || ts <= 0 || age < 3000 || age > 7_200_000) { fail = "SPAM"; shown = "Could not send your message. Please reload the page and try again."; }
    else if (nm.length() < 2 || nm.length() > 80) { fail = "VALIDATION"; shown = "Please enter your name (2 to 80 characters)."; }
    else if (em.length() > 120 || !EMAIL.matcher(em).matches()) { fail = "VALIDATION"; shown = "Please enter a valid email address."; }
    else if (msg.length() < 10 || msg.length() > 2000) { fail = "VALIDATION"; shown = "Please write a message of 10 to 2000 characters."; }
    else if (links(msg) >= 3) { fail = "SPAM"; shown = "Messages with several links are not accepted."; }
    else if (!limiter.allow("c:" + req.getRemoteAddr(), 3, 600_000)) { fail = "RATE_LIMIT"; shown = "Too many messages from this connection. Please try again in a few minutes."; }

    if (fail != null) {
      if (limiter.allow("cf:" + req.getRemoteAddr(), 20, 600_000)) analytics.event(p, vid, sid, EventType.CONTACT_FAILED, fail);   // failed attempts are counted, never stored
      ra.addFlashAttribute("cerr", shown);
    } else {
      ContactMessage m = new ContactMessage(); m.portfolio = p; m.name = nm; m.email = em; m.message = msg; messages.save(m);
      analytics.event(p, vid, sid, EventType.CONTACT_SUCCESS, null);
      ra.addFlashAttribute("cmsg", "Thank you! Your message was sent.");
    }
    return "redirect:/portfolio/" + p.slug + "#contact";
  }
  private static int links(String s) {
    String l = s.toLowerCase(); int n = 0;
    for (String k : new String[]{"http://", "https://", "www."}) for (int i = l.indexOf(k); i >= 0; i = l.indexOf(k, i + k.length())) n++;
    return n;
  }
}
