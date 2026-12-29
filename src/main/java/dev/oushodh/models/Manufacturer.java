package dev.oushodh.models;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * One manufacturer. A value no source gives is {@code null}.
 *
 * <p>On a medicine the API sends only the ID and the name, unless the request asks for {@code
 * expand}: every other getter then gives {@code null}.
 */
public final class Manufacturer extends Model {
  private int id;
  private String name = "";
  private @Nullable List<Name> names;
  private @Nullable Boolean dgdaListed;
  private @Nullable String address;
  private @Nullable String licence;
  private @Nullable String licenceBio;
  private @Nullable String licenceNonBio;
  private @Nullable String licenceValidUntil;
  private @Nullable String dgdaStatus;
  private @Nullable String medicineType;
  private @Nullable String website;
  private @Nullable About about;
  private @Nullable Integer medicines;
  private @Nullable Instant updatedAt;

  Manufacturer() {}

  /** The manufacturer's ID. It stays the same from one data update to the next. */
  public int getId() {
    return id;
  }

  /** The name as the DGDA register spells it. */
  public String getName() {
    return name;
  }

  /**
   * Divisions and other spellings linked to this company. A medicine's {@code manufacturer} can be
   * one of them.
   */
  public @Nullable List<Name> getNames() {
    return names;
  }

  /** {@code true} when the DGDA company list names it. */
  public @Nullable Boolean getDgdaListed() {
    return dgdaListed;
  }

  /** The address the DGDA company list gives. */
  public @Nullable String getAddress() {
    return address;
  }

  /** The licence number, from the DGDA list. */
  public @Nullable String getLicence() {
    return licence;
  }

  /** The licence number for biological products, from the DGDA list. */
  public @Nullable String getLicenceBio() {
    return licenceBio;
  }

  /** The licence number for other products, from the DGDA list. */
  public @Nullable String getLicenceNonBio() {
    return licenceNonBio;
  }

  /** Until when the licence is valid, as the DGDA list writes it. */
  public @Nullable String getLicenceValidUntil() {
    return licenceValidUntil;
  }

  /** The status the DGDA list gives. */
  public @Nullable String getDgdaStatus() {
    return dgdaStatus;
  }

  /** The register that lists it, such as {@code allopathic} or {@code herbal}. */
  public @Nullable String getMedicineType() {
    return medicineType;
  }

  /** The manufacturer's own website. */
  public @Nullable String getWebsite() {
    return website;
  }

  /** A short profile in plain words, or {@code null} when there is none yet. */
  public @Nullable About getAbout() {
    return about;
  }

  /** How many medicines it makes, divisions included. */
  public @Nullable Integer getMedicines() {
    return medicines;
  }

  /** When this record last changed. */
  public @Nullable Instant getUpdatedAt() {
    return updatedAt;
  }

  /** A division or another spelling linked to a manufacturer. */
  public static final class Name extends Model {
    private String name = "";
    private String role = "";

    Name() {}

    public String getName() {
      return name;
    }

    /** {@code division}: a division or unit. {@code name}: another spelling. */
    public String getRole() {
      return role;
    }
  }

  /** A manufacturer's short profile. */
  public static final class About extends Model {
    private List<String> paragraphs = List.of();
    private boolean reviewed;

    About() {}

    public List<String> getParagraphs() {
      return paragraphs;
    }

    /**
     * {@code false} while no person has checked the text. A model writes it from the manufacturer's
     * public pages.
     */
    public boolean isReviewed() {
      return reviewed;
    }
  }
}
