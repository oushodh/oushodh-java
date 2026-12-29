package dev.oushodh.models;

import java.math.BigDecimal;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The whole record of one medicine: one brand in one strength and dosage form. A value no source
 * gives is {@code null}, never a blank, a zero or an estimate.
 */
public class Medicine extends MedicineCard {
  private @Nullable String displayBrand;
  private @Nullable String category;
  private List<String> images = List.of();
  private @Nullable String unit;
  private @Nullable String size;
  private @Nullable String priceSource;
  private List<UnitPrice> unitPrices = List.of();
  private Prices prices = new Prices();
  private @Nullable String descriptionEn;
  private @Nullable String descriptionBn;
  private boolean dgdaListed;
  private @Nullable String medicineType;

  Medicine() {}

  /**
   * The brand to show people: another source's spelling, or {@code getBrand()} without the dosage
   * form and strength its own fields already state. The API always sends it, so {@code null} only
   * means a response without the field.
   */
  public @Nullable String getDisplayBrand() {
    return displayBrand;
  }

  /** Reserved for a symptom category. {@code null} for every medicine today. */
  public @Nullable String getCategory() {
    return category;
  }

  /** Every picture of the medicine, {@code productImage} first. */
  public List<String> getImages() {
    return images;
  }

  /** The pack's unit, such as {@code Strip} or {@code Bottle}. */
  public @Nullable String getUnit() {
    return unit;
  }

  /** The pack's size, such as {@code 10 Tablets} or {@code 200 ml}. */
  public @Nullable String getSize() {
    return size;
  }

  /** Where the price comes from. */
  public @Nullable String getPriceSource() {
    return priceSource;
  }

  /** The unit price in each pack size, cheapest first. Kept for older clients: read prices. */
  public List<UnitPrice> getUnitPrices() {
    return unitPrices;
  }

  /** Every MRP the sources state for the medicine. This is the home of all price data. */
  public Prices getPrices() {
    return prices;
  }

  public @Nullable String getDescriptionEn() {
    return descriptionEn;
  }

  public @Nullable String getDescriptionBn() {
    return descriptionBn;
  }

  /** {@code true} when a DGDA registration (DAR number) links to the medicine. */
  public boolean isDgdaListed() {
    return dgdaListed;
  }

  /**
   * The DGDA register that lists it: {@code allopathic}, {@code homoeopathic}, {@code herbal},
   * {@code ayurvedic} or {@code unani}. {@code null} when no register lists it.
   */
  public @Nullable String getMedicineType() {
    return medicineType;
  }

  /** The unit price in one pack size. */
  public static final class UnitPrice extends Model {
    private @Nullable String size;
    private BigDecimal price = BigDecimal.ZERO;

    UnitPrice() {}

    /** The pack size as the source names it. {@code null} when it names none. */
    public @Nullable String getSize() {
      return size;
    }

    /** MRP in BDT of one unit in that size. */
    public BigDecimal getPrice() {
      return price;
    }
  }
}
