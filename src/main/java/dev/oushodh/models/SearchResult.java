package dev.oushodh.models;

import java.util.List;

/**
 * The best matches for a search.
 *
 * @param <T> the record: a card, or the whole medicine
 */
public final class SearchResult<T> extends Model {
  private List<T> items = List.of();
  private int total;

  SearchResult() {}

  /** The best matches first, at most {@code limit}. */
  public List<T> getItems() {
    return items;
  }

  /** How many medicines match, including those past {@code limit}. */
  public int getTotal() {
    return total;
  }
}
