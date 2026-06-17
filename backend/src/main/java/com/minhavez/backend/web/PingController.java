package com.minhavez.backend.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Health/ping endpoint the frontend hits to confirm the API is reachable (SPEC section 7).
 *
 * <p>Thin by design: no rules logic lives here.
 */
@RestController
@RequestMapping("/api")
public class PingController {

  @GetMapping("/ping")
  public PingResponse ping() {
    return new PingResponse("ok", "minha-vez");
  }

  /** Response payload for {@code GET /api/ping}. */
  public record PingResponse(String status, String service) {}
}
