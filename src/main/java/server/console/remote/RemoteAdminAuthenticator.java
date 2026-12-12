package server.console.remote;

import server.console.model.ConsoleActor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/** Parses and validates hashed, per-staff bearer tokens without retaining raw tokens. */
public final class RemoteAdminAuthenticator {
    public static final String USERS_ENVIRONMENT_VARIABLE = "FORGEMS_ADMIN_API_USERS";
    private static final int SHA_256_BYTES = 32;
    private static final int MINIMUM_RAW_TOKEN_LENGTH = 32;

    private final List<TokenIdentity> identities;

    private RemoteAdminAuthenticator(List<TokenIdentity> identities) {
        this.identities = List.copyOf(identities);
    }

    public static RemoteAdminAuthenticator fromEnvironment() {
        return fromDefinition(System.getenv(USERS_ENVIRONMENT_VARIABLE));
    }

    public static RemoteAdminAuthenticator fromDefinition(String definition) {
        if (definition == null || definition.isBlank()) {
            throw new IllegalArgumentException(
                    USERS_ENVIRONMENT_VARIABLE + " must define at least one remote administrator");
        }

        List<TokenIdentity> identities = new ArrayList<>();
        for (String rawEntry : definition.split(";")) {
            String entry = rawEntry.trim();
            if (entry.isEmpty()) {
                continue;
            }
            String[] fields = entry.split("\\|", -1);
            if (fields.length != 4) {
                throw new IllegalArgumentException(
                        "Remote admin entries must use name|gmLevel|characterId|sha256TokenHash");
            }
            String name = fields[0].trim();
            int gmLevel = parsePositive(fields[1], "GM level");
            int characterId = parsePositive(fields[2], "character ID");
            byte[] tokenHash = parseHash(fields[3]);
            ConsoleActor actor = new ConsoleActor(characterId, name, gmLevel);
            if (identities.stream().anyMatch(existing -> existing.actor().name().equalsIgnoreCase(name))) {
                throw new IllegalArgumentException("Duplicate remote admin name: " + name);
            }
            identities.add(new TokenIdentity(actor, tokenHash));
        }
        if (identities.isEmpty()) {
            throw new IllegalArgumentException("At least one remote administrator is required");
        }
        if (identities.size() > 50) {
            throw new IllegalArgumentException("No more than 50 remote administrators may be configured");
        }
        return new RemoteAdminAuthenticator(identities);
    }

    public Optional<ConsoleActor> authenticate(String rawToken) {
        if (rawToken == null || rawToken.length() < MINIMUM_RAW_TOKEN_LENGTH || rawToken.length() > 512) {
            return Optional.empty();
        }
        byte[] candidate = digest(rawToken.getBytes(StandardCharsets.UTF_8));
        ConsoleActor matched = null;
        for (TokenIdentity identity : identities) {
            if (MessageDigest.isEqual(candidate, identity.tokenHash())) {
                matched = identity.actor();
            }
        }
        return Optional.ofNullable(matched);
    }

    public int configuredUserCount() {
        return identities.size();
    }

    public static String sha256Hex(String rawToken) {
        if (rawToken == null || rawToken.isEmpty()) {
            throw new IllegalArgumentException("Token is required");
        }
        return HexFormat.of().formatHex(digest(rawToken.getBytes(StandardCharsets.UTF_8)));
    }

    private static byte[] digest(byte[] value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static byte[] parseHash(String value) {
        try {
            byte[] hash = HexFormat.of().parseHex(value.trim());
            if (hash.length != SHA_256_BYTES) {
                throw new IllegalArgumentException("Remote admin token hashes must be SHA-256 hex values");
            }
            return hash;
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Remote admin token hashes must be 64 hexadecimal characters", exception);
        }
    }

    private static int parsePositive(String value, String fieldName) {
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed < 1) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Remote admin " + fieldName + " must be positive", exception);
        }
    }

    private record TokenIdentity(ConsoleActor actor, byte[] tokenHash) {
        private TokenIdentity {
            tokenHash = tokenHash.clone();
        }

        @Override
        public byte[] tokenHash() {
            return tokenHash.clone();
        }
    }
}
