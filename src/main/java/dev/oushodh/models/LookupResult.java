package dev.oushodh.models;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** The answer to {@code POST /v1/medicines/lookup}: one item per ref, in the order sent. */
public final class LookupResult extends Model {
  private List<Item> items = List.of();

  LookupResult() {}

  public List<Item> getItems() {
    return items;
  }

  /** The answer for one ref. */
  public static final class Item extends Model {
    private String ref = "";
    private @Nullable Medicine medicine;
    private @Nullable Error error;

    Item() {}

    /** The ref as sent. */
    public String getRef() {
      return ref;
    }

    /** The medicine, or {@code null} when the ref names none: see {@link #getError()}. */
    public @Nullable Medicine getMedicine() {
      return medicine;
    }

    /** Why there is no medicine. {@code null} when there is one. */
    public @Nullable Error getError() {
      return error;
    }
  }

  /** Why a ref gave no medicine. */
  public static final class Error extends Model {
    private String code = "";
    private String message = "";

    Error() {}

    /**
     * {@code not_found}: no medicine has this ID. {@code ambiguous}: a display ID in more than one
     * profile; send the UUID.
     */
    public String getCode() {
      return code;
    }

    public String getMessage() {
      return message;
    }
  }
}
