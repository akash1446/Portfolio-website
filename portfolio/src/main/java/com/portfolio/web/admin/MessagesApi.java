package com.portfolio.web.admin;
import com.portfolio.dto.AdminDtos.*;
import com.portfolio.model.*;
import com.portfolio.repo.ContactMessageRepo;
import com.portfolio.service.AdminContentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController @RequestMapping("/api/admin/messages")
public class MessagesApi {
  private final ContactMessageRepo messages; private final AdminContentService content;
  public MessagesApi(ContactMessageRepo m, AdminContentService c) { messages = m; content = c; }
  private static MessageResponse dto(ContactMessage m) { return new MessageResponse(m.id, m.name, m.email, m.message, m.status.name(), m.createdAt); }
  private ContactMessage mine(User me, Long id) { return messages.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found.")); }
  @GetMapping List<MessageResponse> list(@AuthenticationPrincipal User me) { return messages.findByPortfolioIdOrderByIdDesc(content.portfolio(me).id).stream().map(MessagesApi::dto).toList(); }
  @PutMapping("/{id}/status") MessageResponse status(@AuthenticationPrincipal User me, @PathVariable Long id, @Valid @RequestBody MessageStatusRequest r) {
    ContactMessage m = mine(me, id); m.status = MessageStatus.valueOf(r.status()); return dto(messages.save(m));
  }
  @DeleteMapping("/{id}") ResponseEntity<Void> delete(@AuthenticationPrincipal User me, @PathVariable Long id) { messages.delete(mine(me, id)); return ResponseEntity.noContent().build(); }
}
