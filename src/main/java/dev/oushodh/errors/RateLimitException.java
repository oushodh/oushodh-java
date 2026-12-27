package dev.oushodh.errors;

import org.jspecify.annotations.Nullable;

/**
 * 429 {@code rate_limited}, {@code quota_exceeded}, {@code daily_page_limit}, {@code
 * daily_search_limit}, {@code sweep_paused} or {@code daily_limit}. {@link #getRetryAfter()} is the
 * seconds to wait. Only {@code rate_limited} is retried: for {@code quota_exceeded} it runs to the
 * start of next month, and for the daily codes to midnight in Asia/Dhaka.
 */
public class RateLimitException extends OushodhException {
  private static final long serialVersionUID = 1L;

  private final @Nullable Long retryAfter;

  public RateLimitException(
      String message, @Nullable Integer status, @Nullable String code, @Nullable Long retryAfter) {
    super(message, status, code, null);
    this.retryAfter = retryAfter;
  }

  /** Seconds from the {@code Retry-After} header, or {@code null} when it had none. */
  public @Nullable Long getRetryAfter() {
    return retryAfter;
  }
}
