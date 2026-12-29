package dev.oushodh;

import org.jspecify.annotations.Nullable;

/**
 * The options of {@link Oushodh#search(SearchQuery)}. Leave out what you do not need. The filters
 * match those of {@link MedicineQuery}.
 */
public final class SearchQuery {
  private final String q;
  private @Nullable Integer limit;
  private @Nullable Integer offset;
  private @Nullable String form;
  private @Nullable Integer manufacturer;
  private @Nullable String type;
  private @Nullable Boolean dgdaListed;
  private @Nullable String expand;

  /** What the person typed: brand, generic, manufacturer or alternate-name words, or an ID. */
  public SearchQuery(String q) {
    this.q = q;
  }

  /** Most medicines to return, 1 to 10. The API's default is 10; a bigger number returns 10. */
  public SearchQuery limit(int limit) {
    this.limit = limit;

    return this;
  }

  /** How many of the best matches to skip, to show the next page. The API's default is 0. */
  public SearchQuery offset(int offset) {
    this.offset = offset;

    return this;
  }

  /** Only medicines in this dosage form, written as {@code getDosageForm()} gives it; any case. */
  public SearchQuery form(@Nullable String form) {
    this.form = form;

    return this;
  }

  /** Only medicines of this manufacturer: its {@code getManufacturer().getId()}. */
  public SearchQuery manufacturer(@Nullable Integer manufacturer) {
    this.manufacturer = manufacturer;

    return this;
  }

  /**
   * Only medicines of this medicine system, as {@code getMedicineType()} gives it: {@code
   * allopathic}, {@code homoeopathic}, {@code herbal}, {@code ayurvedic} or {@code unani}. Another
   * value answers 400 with the allowed ones.
   */
  public SearchQuery type(@Nullable String type) {
    this.type = type;

    return this;
  }

  /** {@code true}: only medicines on the DGDA register. {@code false}: only those not on it. */
  public SearchQuery dgdaListed(@Nullable Boolean dgdaListed) {
    this.dgdaListed = dgdaListed;

    return this;
  }

  /**
   * {@code manufacturer} gives each medicine's whole manufacturer in place of its ID and name. It
   * needs a paid plan.
   */
  public SearchQuery expand(@Nullable String expand) {
    this.expand = expand;

    return this;
  }

  String getQ() {
    return q;
  }

  @Nullable Integer getLimit() {
    return limit;
  }

  @Nullable Integer getOffset() {
    return offset;
  }

  @Nullable String getForm() {
    return form;
  }

  @Nullable Integer getManufacturer() {
    return manufacturer;
  }

  @Nullable String getType() {
    return type;
  }

  @Nullable Boolean getDgdaListed() {
    return dgdaListed;
  }

  @Nullable String getExpand() {
    return expand;
  }
}
