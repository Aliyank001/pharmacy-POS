package pk.mediflow.auth;

import java.util.UUID;

/** Internal storage only. Never serialize credential or CNIC hashes in an API response. */
record AdminAccount(UUID id, String name, String email, String cnicHash, String maskedCnic, String passwordHash) { }
