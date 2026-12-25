package com.cyberseva.security;

/**
 * Context-aware output encoding helpers (defense-in-depth alongside JSTL &lt;c:out&gt;).
 */
public final class OutputEncoder {
    private OutputEncoder() {
    }

    public static String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(input.length() + 16);
        for (char c : input.toCharArray()) {
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#x27;");
                case '/' -> out.append("&#x2F;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Sanitizes a filename for Content-Disposition header and display (removes paths and quotes).
     */
    public static String sanitizeDisplayFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "document";
        }
        String base = filename.replace('\\', '/');
        int idx = base.lastIndexOf('/');
        if (idx >= 0) {
            base = base.substring(idx + 1);
        }
        base = base.replaceAll("[^A-Za-z0-9._-]", "_");
        base = base.replaceAll("\\.{2,}", ".");
        if (base.isBlank() || base.startsWith(".")) {
            base = "document" + base;
        }
        if (base.length() > 150) {
            int dot = base.lastIndexOf('.');
            String ext = dot > 0 && dot >= base.length() - 6 ? base.substring(dot) : "";
            base = base.substring(0, 150 - ext.length()) + ext;
        }
        return base;
    }
}
