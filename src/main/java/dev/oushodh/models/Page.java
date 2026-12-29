package dev.oushodh.models;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * One page of a list.
 *
 * @param <T> the record: a card, or the whole record from a {@code Full} call
 */
public final class Page<T> extends Model {
  private List<T> items = List.of();
  private @Nullable String next;
  private int total;

  Page() {}

  /** The records on this page. */
  public List<T> getItems() {
    return items;
  }

  /** Pass it back as {@code cursor} for the next page. {@code null} on the last page. */
  public @Nullable String getNext() {
    return next;
  }

  /** How many records match, across all pages. */
  public int getTotal() {
    return total;
  }
}
