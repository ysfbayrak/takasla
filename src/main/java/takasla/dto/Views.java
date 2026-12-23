package takasla.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import takasla.model.LegacyLabels;

public final class Views {

  private Views() {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record ListingView(
    long listingId,
    long userId,
    String title,
    String description,
    String category,
    String condition,
    String status,
    Timestamp createdAt,
    String version,
    String username,
    BigDecimal ratingScore,
    String images
  ) {
    public ListingView {
      category = LegacyLabels.category(category);
      condition = LegacyLabels.condition(condition);
    }
  }

  @JsonNaming(SnakeCaseStrategy.class)
  public record Message(long senderUserId, String content, Timestamp sentAt) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Rating(String username, long userId, BigDecimal ratingScore, long reviewCount) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record ReviewView(String username, int rating, String comment, Timestamp createdAt) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Profile(@JsonUnwrapped Rating rating, List<ReviewView> reviews) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Identity(String role, String email, boolean isSuspended) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Favorite(long listingId) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Notification(
    long notificationId,
    long userId,
    long offerId,
    String content,
    Timestamp createdAt,
    Timestamp readAt
  ) {
    public Notification {
      content = LegacyLabels.notice(content);
    }
  }

  @JsonNaming(SnakeCaseStrategy.class)
  public record OfferView(
    long offerId,
    long senderUserId,
    long receiverUserId,
    BigDecimal cashDifference,
    String status,
    Timestamp createdAt,
    String version,
    String sender,
    String receiver,
    Long dealId,
    String dealStatus,
    String senderTrackingCode,
    String receiverTrackingCode,
    Timestamp senderReceivedAt,
    Timestamp receiverReceivedAt,
    Integer rating,
    String items
  ) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Member(long userId, String username, boolean isSuspended) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record ReportView(
    long reportId,
    long reporterUserId,
    Long listingId,
    Long dealId,
    String reason,
    String status,
    Timestamp createdAt,
    String username,
    String title,
    String listingStatus,
    Long owner,
    boolean removable
  ) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Dispute(
    long dealId,
    long senderUserId,
    long receiverUserId,
    String senderTrackingCode,
    String receiverTrackingCode
  ) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record AdminData(List<Member> users, List<ReportView> reports, List<Dispute> disputes) {}

  @JsonNaming(SnakeCaseStrategy.class)
  public record Dashboard(
    @JsonUnwrapped Profile profile,
    @JsonUnwrapped Identity identity,
    List<ListingView> mine,
    List<Favorite> favorites,
    List<Notification> notifications,
    List<OfferView> offers,
    @JsonUnwrapped AdminData admin
  ) {}
}
