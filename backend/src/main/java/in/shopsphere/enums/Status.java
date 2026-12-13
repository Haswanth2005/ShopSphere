package in.shopsphere.enums;

public enum Status {
  PENDING,
  CONFIRMED,
  PROCESSING,
  SHIPPED,
  OUT_FOR_DELIVERY,
  DELIVERED,
  CANCELLED;

  public boolean allows(Status next) {
    return next == CANCELLED
        ? ordinal() <= PROCESSING.ordinal()
        : ordinal() < DELIVERED.ordinal() && next.ordinal() == ordinal() + 1;
  }
}
