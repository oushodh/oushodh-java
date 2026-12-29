package dev.oushodh;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** The options of {@link Oushodh#listMedicines(MedicineQuery)}. Leave out what you do not need. */
public final class MedicineQuery {
  private @Nullable Integer limit;
  private @Nullable String cursor;
  private @Nullable Instant updatedSince;
  private @Nullable String q;
  private @Nullable String generic;
  private @Nullable String form;
  private @Nullable Integer manufacturer;
  private @Nullable String type;
  private @Nullable Boolean dgdaListed;
  private @Nullable String expand;

  /** Medicines on one page, 1 to 10. The API's default is 10; a bigger number returns 10. */
  public MedicineQuery limit(int limit) {
    this.limit = limit;

    return this;
  }

  /** The {@code next} value from the page before. Leave it out for the first page. */
  public MedicineQuery cursor(@Nullable String cursor) {
    this.cursor = cursor;

    return this;
  }

  /**
   * Only medicines changed at or after this time, oldest change first. It is sent in UTC, in whole
   * seconds.
   */
  public MedicineQuery updatedSince(@Nullable Instant updatedSince) {
    this.updatedSince = updatedSince;

    return this;
  }

  /**
   * Only medicines whose brand, generic or manufacturer starts with these words, or whose ID
   * matches.
   */
  public MedicineQuery q(@Nullable String q) {
    this.q = q;

    return this;
  }

  /**
   * Only medicines with this generic, written as {@code getGenericName()} gives it; any case. The
   * result is the medicines with this generic.
   */
  public MedicineQuery generic(@Nullable String generic) {
    this.generic = generic;

    return this;
  }

  /** Only medicines in this dosage form, written as {@code getDosageForm()} gives it; any case. */
  public MedicineQuery form(@Nullable String form) {
    this.form = form;

    return this;
  }

  /**
   * Only medicines of this manufacturer: its {@code getManufacturer().getId()}. A division's
   * medicines count under its company.
   */
  public MedicineQuery manufacturer(@Nullable Integer manufacturer) {
    this.manufacturer = manufacturer;

    return this;
  }

  /**
   * Only medicines of this medicine system, as {@code getMedicineType()} gives it: {@code
   * allopathic}, {@code homoeopathic}, {@code herbal}, {@code ayurvedic} or {@code unani}. Another
   * value answers 400 with the allowed ones.
   */
  public MedicineQuery type(@Nullable String type) {
    this.type = type;

    return this;
  }

  /** {@code true}: only medicines on the DGDA register. {@code false}: only those not on it. */
  public MedicineQuery dgdaListed(@Nullable Boolean dgdaListed) {
    this.dgdaListed = dgdaListed;

    return this;
  }

  /**
   * {@code manufacturer} gives each medicine's whole manufacturer in place of its ID and name. It
   * needs a paid plan.
   */
  public MedicineQuery expand(@Nullable String expand) {
    this.expand = expand;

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

  @Nullable String getQ() {
    return q;
  }

  @Nullable String getGeneric() {
    return generic;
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
