package pk.mediflow.auth;

import java.util.UUID;

public record AdminView(UUID id, String name, String email, String maskedCnic, String role) { }
