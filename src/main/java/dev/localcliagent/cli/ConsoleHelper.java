package dev.localcliagent.cli;

/**
 * Lightweight ANSI terminal helper for colored output and simple panel/box rendering.
 */
public final class ConsoleHelper {

    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String DIM = "\u001B[2m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String CYAN = "\u001B[36m";
    private static final String BLUE = "\u001B[34m";

    private ConsoleHelper() {
    }

    public static void printPanel(String title, String body, String borderColor) {
        String color = switch (borderColor) {
            case "blue" -> BLUE;
            case "green" -> GREEN;
            case "red" -> RED;
            case "cyan" -> CYAN;
            default -> "";
        };

        int width = 60;
        String top = color + "╭─ " + title + " " + "─".repeat(Math.max(0, width - title.length() - 4)) + "╮" + RESET;
        String bottom = color + "╰" + "─".repeat(width - 1) + "╯" + RESET;

        System.out.println(top);
        for (String line : body.split("\n")) {
            System.out.println(color + "│" + RESET + " " + line);
        }
        System.out.println(bottom);
    }

    public static void toolCall(String name, Object arguments) {
        System.out.println("  " + DIM + "tool →" + RESET + " " + BOLD + CYAN + name + RESET
                + " " + DIM + arguments + RESET);
    }

    public static void toolDone() {
        System.out.println("  " + DIM + GREEN + "✓ done" + RESET);
    }

    public static void toolError(String message) {
        System.out.println("  " + DIM + RED + "✗ " + message + RESET);
    }

    public static void error(String message) {
        System.out.println(RED + "Error: " + message + RESET);
    }

    public static void dim(String message) {
        System.out.println(DIM + message + RESET);
    }

    public static String bold(String text) {
        return BOLD + text + RESET;
    }

    public static String green(String text) {
        return GREEN + text + RESET;
    }

    public static String cyan(String text) {
        return CYAN + text + RESET;
    }

    public static String red(String text) {
        return RED + text + RESET;
    }
}
