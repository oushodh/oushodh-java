package dev.oushodh.models;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** One page of manufacturers, from {@code GET /v1/manufacturers}. */
public final class ManufacturerPage extends Model {
  private List<Manufacturer> items = List.of();
  private @Nullable String next;
  private int total;

  ManufacturerPage() {}

  /** The manufacturers on this page. */
  public List<Manufacturer> getItems() {
    return items;
  }

  /** Pass it back as {@code cursor} for the next page. {@code null} on the last page. */
  public @Nullable String getNext() {
    return next;
  }

  /** How many manufacturers match, across all pages. */
  public int getTotal() {
    return total;
  }
}
