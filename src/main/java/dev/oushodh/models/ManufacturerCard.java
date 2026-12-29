package dev.oushodh.models;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * The short record of a manufacturer that lists give. {@code getManufacturer(id)} reads the rest.
 */
public final class ManufacturerCard extends Model {
  private int id;
  private String name = "";
  private @Nullable String medicineType;
  private int medicines;
  private Instant updatedAt = Instant.EPOCH;

  ManufacturerCard() {}

  /** The manufacturer's ID. It stays the same from one data update to the next. */
  public int getId() {
    return id;
  }

  /** The name as the DGDA register spells it. */
  public String getName() {
    return name;
  }

  /** The register that lists it, such as {@code allopathic} or {@code herbal}. */
  public @Nullable String getMedicineType() {
    return medicineType;
  }

  /** How many medicines it makes, divisions included. */
  public int getMedicines() {
    return medicines;
  }

  /** When this record last changed. */
  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
