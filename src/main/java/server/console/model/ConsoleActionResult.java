package server.console.model;

public record ConsoleActionResult(boolean success, String message) {
    public static ConsoleActionResult success(String message) {
        return new ConsoleActionResult(true, message);
    }

    public static ConsoleActionResult failure(String message) {
        return new ConsoleActionResult(false, message);
    }
}
