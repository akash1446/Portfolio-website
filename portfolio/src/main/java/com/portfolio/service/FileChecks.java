package com.portfolio.service;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
/** Upload checks. The browser-supplied content type is never trusted: the file's first bytes decide what it is. */
public final class FileChecks {
  public static final long MAX_BYTES = 5L * 1024 * 1024;
  private FileChecks() {}
  public static boolean isPdf(byte[] b) { return b.length > 5 && new String(b, 0, 5, StandardCharsets.ISO_8859_1).equals("%PDF-"); }
  public static boolean isPng(byte[] b) { return b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G' && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A; }
  public static boolean isJpeg(byte[] b) { return b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF; }
  /** Returns "application/pdf", "image/png" or "image/jpeg", or null when the bytes are none of them. */
  public static String detect(byte[] b) { return isPdf(b) ? "application/pdf" : isPng(b) ? "image/png" : isJpeg(b) ? "image/jpeg" : null; }
  public static String extensionFor(String contentType) { return switch (contentType) { case "application/pdf" -> ".pdf"; case "image/png" -> ".png"; default -> ".jpg"; }; }
  /** Keeps only a safe file name (no path, no control characters, at most 120 characters) that ends with the right extension. */
  public static String safeName(String original, String fallbackBase, String ext) {
    String n = original == null ? "" : original.replace('\\', '/');
    n = n.substring(n.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"<>:*?|]", "").trim();
    if (n.toLowerCase(Locale.ROOT).endsWith(ext)) n = n.substring(0, n.length() - ext.length());
    n = n.replaceAll("\\s+", " ").trim();
    if (n.isEmpty()) n = fallbackBase;
    if (n.length() > 100) n = n.substring(0, 100);
    return n + ext;
  }
  public static ResponseStatusException bad(String msg) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg); }
}
