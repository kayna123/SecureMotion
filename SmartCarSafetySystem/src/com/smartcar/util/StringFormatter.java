package com.smartcar.util;

/**
 * Utility class for formatting console headers and emergency banners.
 */
public class StringFormatter {
    private StringFormatter() {}

    public static String createHeader(String title) {
        int width = 50;
        StringBuilder sb = new StringBuilder();
        sb.append("+").append("-".repeat(width - 2)).append("+\n");
        int padding = Math.max(0, (width - 2 - title.length()) / 2);
        sb.append("|").append(" ".repeat(padding)).append(title);
        int rightPad = Math.max(0, width - 2 - padding - title.length());
        sb.append(" ".repeat(rightPad)).append("|\n");
        sb.append("+").append("-".repeat(width - 2)).append("+");
        return sb.toString();
    }

    public static String formatEmergency(String message) {
        return "\n**************************************************\n"
                + "*** EMERGENCY ALERT: " + message + " ***\n"
                + "**************************************************\n";
    }
}
