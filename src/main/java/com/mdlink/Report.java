package com.mdlink;

import java.util.List;

public class Report {

    public static void print(List<Checker.Issue> issues, String format, boolean quiet) {
        if ("json".equalsIgnoreCase(format)) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < issues.size(); i++) {
                Checker.Issue is = issues.get(i);
                if (i > 0) {
                    sb.append(",");
                }
                sb.append(String.format(
                        "{\"file\":\"%s\",\"line\":%d,\"link\":\"%s\",\"reason\":\"%s\"}",
                        esc(is.file.toString()), is.line, esc(is.link), esc(is.reason)));
            }
            sb.append("]");
            System.out.println(sb);
            return;
        }
        if (issues.isEmpty()) {
            if (!quiet) {
                System.out.println("No broken links found.");
            }
            return;
        }
        for (Checker.Issue is : issues) {
            System.out.printf("%s:%d: %s (%s)%n", is.file, is.line, is.link, is.reason);
        }
        System.out.printf("%n%d broken link(s).%n", issues.size());
    }

    private static String esc(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
