package dev.oushodh;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * The options of {@link Oushodh#listManufacturers(ManufacturerQuery)}. Leave out what you do not
 * need.
 */
public final class ManufacturerQuery {
  private @Nullable Integer limit;
  private @Nullable String cursor;
  private @Nullable Instant updatedSince;

  /** Manufacturers on one page, 1 to 10. The API's default is 10; a bigger number returns 10. */
  public ManufacturerQuery limit(int limit) {
    this.limit = limit;

    return this;
  }

  /** The {@code next} value from the page before. Leave it out for the first page. */
  public ManufacturerQuery cursor(@Nullable String cursor) {
    this.cursor = cursor;

    return this;
  }

  /**
   * Only manufacturers changed at or after this time, oldest change first. It is sent in UTC, in
   * whole seconds.
   */
  public ManufacturerQuery updatedSince(@Nullable Instant updatedSince) {
    this.updatedSince = updatedSince;

    return this;
  }

  @Nullable Integer getLimit() {
    return limit;
  }

  @Nullable String getCursor() {
    return cursor;
  }

  @Nullable Instant getUpdatedSince() {
    return updatedSince;
  }
}
