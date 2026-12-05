package com.mdlink;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts links from Markdown text. */
public class LinkExtractor {

    public static class Link {
        public final int line;
        public final String text;
        public final String target;
        public final boolean image;

        public Link(int line, String text, String target, boolean image) {
            this.line = line;
            this.text = text;
            this.target = target;
            this.image = image;
        }
    }

    private static final Pattern INLINE =
            Pattern.compile("(!?)\\[([^\\]]*)\\]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)");
    private static final Pattern REF_DEF =
            Pattern.compile("^\\s*\\[([^\\]]+)\\]:\\s*(\\S+)", Pattern.MULTILINE);
    private static final Pattern REF_USE =
            Pattern.compile("\\[([^\\]]+)\\]\\[([^\\]]*)\\]");

    public static List<Link> extract(String content) {
        List<Link> result = new ArrayList<>();
        Map<String, String> refs = new HashMap<>();
        Matcher rd = REF_DEF.matcher(content);
        while (rd.find()) {
            refs.put(rd.group(1).trim().toLowerCase(), rd.group(2).trim());
        }
        String[] lines = content.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Matcher m = INLINE.matcher(line);
            while (m.find()) {
                boolean image = "!".equals(m.group(1));
                result.add(new Link(i + 1, m.group(2), m.group(3), image));
            }
            Matcher ru = REF_USE.matcher(line);
            while (ru.find()) {
                String text = ru.group(1);
                String key = ru.group(2).trim();
                if (key.isEmpty()) {
                    key = text.trim();
                }
                String target = refs.get(key.toLowerCase());
                if (target != null) {
                    boolean image = ru.start() > 0 && line.charAt(ru.start() - 1) == '!';
                    result.add(new Link(i + 1, text, target, image));
                }
            }
        }
        return result;
    }
}
