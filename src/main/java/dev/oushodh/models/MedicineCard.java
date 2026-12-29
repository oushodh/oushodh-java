package dev.oushodh.models;

import java.math.BigDecimal;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * The short record of a medicine that lists and name search give. A value no source gives is {@code
 * null}. {@code getMedicine(ref)} reads the rest. A whole {@link Medicine} is a card too.
 */
public class MedicineCard extends Model {
  private String id = "";
  private String uuid = "";
  private String productName = "";
  private String brand = "";
  private @Nullable String strength;
  private @Nullable String dosageForm;
  private @Nullable String genericName;
  private @Nullable Manufacturer manufacturer;
  private @Nullable BigDecimal price;
  private @Nullable String pricePer;
  private @Nullable String productImage;
  private Instant lastUpdated = Instant.EPOCH;

  MedicineCard() {}

  /** The medicine's ID in your account's ID profile, such as {@code MED-012933}. */
  public String getId() {
    return id;
  }

  /** The key that never changes. Store it to match a medicine across syncs. */
  public String getUuid() {
    return uuid;
  }

  /** Brand, strength and dosage form together, such as {@code Napa 500 mg Tablet}. */
  public String getProductName() {
    return productName;
  }

  public String getBrand() {
    return brand;
  }

  public @Nullable String getStrength() {
    return strength;
  }

  public @Nullable String getDosageForm() {
    return dosageForm;
  }

  public @Nullable String getGenericName() {
    return genericName;
  }

  /**
   * The manufacturer's id and name, or the whole object with {@code expand}. {@code null} when the
   * medicine has none.
   */
  public @Nullable Manufacturer getManufacturer() {
    return manufacturer;
  }

  /**
   * MRP in BDT of what {@link #getPricePer()} names. {@code null} when the medicine has a price for
   * each size: a whole {@link Medicine} has them in {@code getPrices()}.
   */
  public @Nullable BigDecimal getPrice() {
    return price;
  }

  /** What {@link #getPrice()} buys, such as {@code unit}. Never show the price without it. */
  public @Nullable String getPricePer() {
    return pricePer;
  }

  /** The address of the medicine's picture. {@code null} when there is none. */
  public @Nullable String getProductImage() {
    return productImage;
  }

  /** When any field of this record last changed. Sync uses it. */
  public Instant getLastUpdated() {
    return lastUpdated;
  }
}
