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
            Pattern.compile("(!?)\\[([^\\]]*)\\]\\((?:<([^>]+)>|([^)\\s]+))(?:\\s+(?:\"[^\"]*\"|'[^']*'|\\([^)]*\\)))?\\)");
    private static final Pattern REF_DEF =
            Pattern.compile("^\\s*\\[([^\\]]+)\\]:\\s*(?:<([^>]+)>|(\\S+))", Pattern.MULTILINE);
    private static final Pattern REF_USE =
            Pattern.compile("\\[([^\\]]+)\\]\\[([^\\]]*)\\]");
    private static final Pattern SHORTCUT_REF =
            Pattern.compile("(?<!\\])!?\\[([^\\]]+)\\](?!\\(|\\[|:)");
    private static final Pattern INLINE_CODE =
            Pattern.compile("`+[^`]*`+");

    public static List<Link> extract(String content) {
        List<Link> result = new ArrayList<>();
        Map<String, String> refs = new HashMap<>();

        boolean inFence = false;
        for (String line : content.split("\n", -1)) {
            String trimmed = line.trim();
            if (isFence(trimmed)) {
                inFence = !inFence;
                continue;
            }
            if (inFence) {
                continue;
            }
            Matcher rd = REF_DEF.matcher(line);
            while (rd.find()) {
                String key = rd.group(1).trim().toLowerCase();
                String target = rd.group(2);
                if (target == null) {
                    target = rd.group(3);
                }
                if (target != null) {
                    refs.put(key, stripAngles(target.trim()));
                }
            }
        }

        inFence = false;
        String[] lines = content.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (isFence(trimmed)) {
                inFence = !inFence;
                continue;
            }
            if (inFence) {
                continue;
            }
            String processed = maskInlineCode(line);
            Matcher m = INLINE.matcher(processed);
            while (m.find()) {
                boolean image = "!".equals(m.group(1));
                String target = m.group(3);
                if (target == null) {
                    target = m.group(4);
                }
                result.add(new Link(i + 1, m.group(2), target, image));
            }
            Matcher ru = REF_USE.matcher(processed);
            while (ru.find()) {
                String text = ru.group(1);
                String key = ru.group(2).trim();
                if (key.isEmpty()) {
                    key = text.trim();
                }
                String target = refs.get(key.toLowerCase());
                if (target != null) {
                    boolean image = ru.start() > 0 && processed.charAt(ru.start() - 1) == '!';
                    result.add(new Link(i + 1, text, target, image));
                }
            }
            Matcher rs = SHORTCUT_REF.matcher(processed);
            while (rs.find()) {
                String text = rs.group(1);
                String key = text.trim();
                if (key.isEmpty()) {
                    continue;
                }
                String target = refs.get(key.toLowerCase());
                if (target != null) {
                    boolean image = rs.group(0).startsWith("!");
                    result.add(new Link(i + 1, text, target, image));
                }
            }
        }
        return result;
    }

    private static boolean isFence(String trimmed) {
        return trimmed.startsWith("```") || trimmed.startsWith("~~~");
    }

    private static String maskInlineCode(String line) {
        Matcher m = INLINE_CODE.matcher(line);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            StringBuilder spaces = new StringBuilder();
            for (int i = 0; i < m.group().length(); i++) {
                spaces.append(' ');
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(spaces.toString()));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String stripAngles(String target) {
        if (target.startsWith("<") && target.endsWith(">") && target.length() > 2) {
            return target.substring(1, target.length() - 1).trim();
        }
        return target;
    }
}
