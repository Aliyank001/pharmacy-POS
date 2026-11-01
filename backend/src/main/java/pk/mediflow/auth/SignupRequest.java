package pk.mediflow.auth;

public record SignupRequest(String name, String email, String cnic, String password, String confirmPassword) { }
