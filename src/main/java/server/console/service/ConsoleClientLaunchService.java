package server.console.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Starts the local ForgeMS client from the same launcher-settings.json used
 * by the ForgeMS Launcher. This service never starts Java, changes WZ files,
 * or applies client patches; it is only a convenience action for the local
 * server-side console.
 */
public final class ConsoleClientLaunchService {
    private static final String SETTINGS_FILE = "launcher-settings.json";
    private static final String DEFAULT_EXECUTABLE = "ForgeMS.exe";

    public LaunchResult launch() {
        try {
            Target target = resolveTarget();
            if (target == null) {
                return LaunchResult.failure(
                        "Launcher configuration was not found. Set FORGEMS_LAUNCHER_SETTINGS or FORGEMS_CLIENT_ROOT.");
            }
            if (!Files.isRegularFile(target.executable())) {
                return LaunchResult.failure(
                        "ForgeMS.exe was not found at " + target.executable()
                                + ". Verify clientRoot in launcher-settings.json or FORGEMS_CLIENT_ROOT.");
            }

            List<String> command = new ArrayList<>();
            command.add(target.executable().toString());
            command.addAll(splitArguments(target.arguments()));
            Process process = new ProcessBuilder(command)
                    .directory(target.workingDirectory().toFile())
                    .start();
            return LaunchResult.success(
                    "FORGE launch successful — ForgeMS started (PID " + process.pid() + ") from "
                            + target.workingDirectory() + ".");
        } catch (IOException | RuntimeException exception) {
            return LaunchResult.failure("FORGE launch failed: " + exception.getMessage());
        }
    }

    private Target resolveTarget() throws IOException {
        String settingsOverride = env("FORGEMS_LAUNCHER_SETTINGS");
        Path settingsPath = firstExisting(settingsOverride, settingsCandidates());
        JsonObject settings = null;
        Path settingsDirectory = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        if (settingsPath != null) {
            settings = JsonParser.parseString(Files.readString(settingsPath)).getAsJsonObject();
            Path parent = settingsPath.getParent();
            if (parent != null) {
                settingsDirectory = parent;
            }
        }

        String configuredRoot = env("FORGEMS_CLIENT_ROOT");
        if (configuredRoot.isBlank()) {
            configuredRoot = setting(settings, "clientRoot");
        }
        if (configuredRoot.isBlank() && settingsPath == null) {
            return null;
        }
        Path root = expandPath(configuredRoot.isBlank() ? "." : configuredRoot, settingsDirectory);

        String executable = env("FORGEMS_CLIENT_EXECUTABLE");
        if (executable.isBlank()) {
            executable = setting(settings, "clientExecutable");
        }
        if (executable.isBlank()) {
            executable = DEFAULT_EXECUTABLE;
        }
        String arguments = System.getenv("FORGEMS_CLIENT_ARGUMENTS");
        if (arguments == null) {
            arguments = setting(settings, "clientArguments");
        }
        if (arguments == null) {
            arguments = "";
        }
        Path executablePath = Path.of(executable);
        if (!executablePath.isAbsolute()) {
            executablePath = root.resolve(executablePath);
        }
        return new Target(root.normalize(), executablePath.toAbsolutePath().normalize(), arguments);
    }

    private List<Path> settingsCandidates() {
        Path workingDirectory = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        List<Path> candidates = new ArrayList<>();
        candidates.add(workingDirectory.resolve(SETTINGS_FILE));
        candidates.add(workingDirectory.resolve("tools").resolve("ForgeMS.Launcher").resolve(SETTINGS_FILE));
        Path current = workingDirectory;
        for (int depth = 0; current != null && depth < 5; depth++, current = current.getParent()) {
            candidates.add(current.resolve(SETTINGS_FILE));
            candidates.add(current.resolve("ForgeMS.Launcher").resolve(SETTINGS_FILE));
        }
        return candidates;
    }

    private static Path firstExisting(String override, List<Path> candidates) {
        if (!override.isBlank()) {
            Path path = expandPath(override, Path.of(System.getProperty("user.dir", ".")));
            return Files.isRegularFile(path) ? path : null;
        }
        return candidates.stream().map(Path::toAbsolutePath).map(Path::normalize)
                .filter(Files::isRegularFile).findFirst().orElse(null);
    }

    private static String setting(JsonObject settings, String name) {
        if (settings == null || !settings.has(name) || settings.get(name).isJsonNull()) {
            return "";
        }
        return settings.get(name).getAsString();
    }

    private static String env(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value.trim();
    }

    private static Path expandPath(String configured, Path relativeTo) {
        String expanded = configured.trim();
        for (String key : System.getenv().keySet()) {
            expanded = expanded.replace("%" + key + "%", System.getenv(key));
        }
        Path path = Path.of(expanded);
        return (path.isAbsolute() ? path : relativeTo.resolve(path)).toAbsolutePath().normalize();
    }

    private static List<String> splitArguments(String arguments) {
        List<String> values = new ArrayList<>();
        if (arguments == null || arguments.isBlank()) {
            return values;
        }
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < arguments.length(); index++) {
            char character = arguments.charAt(index);
            if (character == '"') {
                quoted = !quoted;
            } else if (Character.isWhitespace(character) && !quoted) {
                if (current.length() > 0) {
                    values.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(character);
            }
        }
        if (current.length() > 0) {
            values.add(current.toString());
        }
        return values;
    }

    public record LaunchResult(boolean success, String message) {
        public static LaunchResult success(String message) {
            return new LaunchResult(true, message);
        }

        public static LaunchResult failure(String message) {
            return new LaunchResult(false, message == null || message.isBlank()
                    ? "Windows could not start ForgeMS." : message);
        }
    }

    private record Target(Path workingDirectory, Path executable, String arguments) {
    }
}
