package takasla.model;

public record Credentials(long userId, String passwordHash, boolean isSuspended) {}
