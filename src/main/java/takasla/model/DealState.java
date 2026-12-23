package takasla.model;

public record DealState(
  String status,
  String senderTrackingCode,
  String receiverTrackingCode,
  java.sql.Timestamp senderReceivedAt,
  java.sql.Timestamp receiverReceivedAt
) {}
