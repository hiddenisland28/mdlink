package com.mdlink;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Checks extracted links against the filesystem and optionally the network. */
public class Checker {

    public static class Issue {
        public final Path file;
        public final int line;
        public final String link;
        public final String reason;

        public Issue(Path file, int line, String link, String reason) {
            this.file = file;
            this.line = line;
            this.link = link;
            this.reason = reason;
        }
    }

    private final CliOptions opts;
    private final HttpClient http;

    public Checker(CliOptions opts) {
        this.opts = opts;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public List<Issue> checkAll(List<Path> files) {
        List<Issue> all = new ArrayList<>();
        for (Path f : files) {
            all.addAll(checkFile(f));
        }
        return all;
    }

    private List<Issue> checkFile(Path file) {
        List<Issue> issues = new ArrayList<>();
        String content;
        try {
            content = Files.readString(file);
        } catch (Exception e) {
            issues.add(new Issue(file, 0, "", "cannot read: " + e.getMessage()));
            return issues;
        }
        List<LinkExtractor.Link> links = LinkExtractor.extract(content);
        Set<String> headings = anchors(content);
        Path baseDir = file.toAbsolutePath().getParent();
        if (baseDir == null) {
            baseDir = Paths.get(".").toAbsolutePath().normalize();
        }
        for (LinkExtractor.Link link : links) {
            String target = link.target.trim();
            if (target.isEmpty()) {
                continue;
            }
            if (target.startsWith("#")) {
                String frag = target.substring(1);
                if (!frag.isEmpty() && !headings.contains(slug(frag))) {
                    issues.add(new Issue(file, link.line, target, "anchor not found: #" + frag));
                }
                continue;
            }
            if (isSkippableScheme(target)) {
                continue;
            }
            if (isRemote(target)) {
                if (opts.checkRemote && !checkRemote(target)) {
                    issues.add(new Issue(file, link.line, target, "remote link not reachable"));
                }
                continue;
            }
            checkLocal(file, baseDir, target, link, issues);
        }
        return issues;
    }

    private void checkLocal(Path sourceFile, Path baseDir, String target,
                            LinkExtractor.Link link, List<Issue> issues) {
        String pathPart = target;
        String fragment = "";
        int hash = target.indexOf('#');
        if (hash >= 0) {
            pathPart = target.substring(0, hash);
            fragment = target.substring(hash + 1);
        }
        int query = pathPart.indexOf('?');
        if (query >= 0) {
            pathPart = pathPart.substring(0, query);
        }
        pathPart = percentDecode(pathPart);
        Path resolved;
        if (pathPart.isEmpty()) {
            resolved = sourceFile;
        } else if (pathPart.startsWith("/")) {
            Path root = opts.root != null ? opts.root.toAbsolutePath().normalize()
                    : Paths.get(".").toAbsolutePath().normalize();
            resolved = root.resolve(pathPart.substring(1)).normalize();
        } else {
            resolved = baseDir.resolve(pathPart).normalize();
        }
        if (!Files.exists(resolved)) {
            issues.add(new Issue(sourceFile, link.line, target,
                    "file not found: " + resolved));
            return;
        }
        if (!fragment.isEmpty()) {
            try {
                String content = Files.readString(resolved);
                Set<String> hs = anchors(content);
                if (!hs.contains(slug(fragment))) {
                    issues.add(new Issue(sourceFile, link.line, target,
                            "anchor not found: #" + fragment));
                }
            } catch (Exception e) {
                // ignore unreadable target
            }
        }
    }

    private boolean isRemote(String t) {
        return t.startsWith("http://") || t.startsWith("https://") || t.startsWith("//");
    }

    private boolean isSkippableScheme(String target) {
        String lower = target.toLowerCase(Locale.ROOT);
        return lower.startsWith("mailto:") || lower.startsWith("tel:")
                || lower.startsWith("data:") || lower.startsWith("javascript:")
                || lower.startsWith("vbscript:") || lower.startsWith("ftp:")
                || lower.startsWith("irc:") || lower.startsWith("magnet:");
    }

    private boolean checkRemote(String target) {
        String url = target.startsWith("//") ? "https:" + target : target;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "mdlink")
                    .build();
            HttpResponse<Void> resp = http.send(req, HttpResponse.BodyHandlers.discarding());
            int code = resp.statusCode();
            if (code >= 200 && code < 400) {
                return true;
            }
            if (code == 405 || code == 403) {
                HttpRequest get = HttpRequest.newBuilder(URI.create(url))
                        .GET()
                        .timeout(Duration.ofSeconds(15))
                        .header("User-Agent", "mdlink")
                        .build();
                HttpResponse<Void> r2 = http.send(get, HttpResponse.BodyHandlers.discarding());
                return r2.statusCode() >= 200 && r2.statusCode() < 400;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private Set<String> anchors(String content) {
        Set<String> set = new HashSet<>();
        Map<String, Integer> seen = new HashMap<>();
        String[] lines = content.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            String headingText = null;
            if (trimmed.startsWith("#")) {
                int j = 0;
                while (j < trimmed.length() && trimmed.charAt(j) == '#') {
                    j++;
                }
                if (j > 0 && j < trimmed.length() && trimmed.charAt(j) == ' ') {
                    String text = trimmed.substring(j).trim();
                    text = text.replaceAll("\\s+#+\\s*$", "");
                    headingText = text;
                }
            } else if (i + 1 < lines.length && !trimmed.isEmpty()) {
                String next = lines[i + 1].trim();
                if (next.matches("=+") || next.matches("-+")) {
                    headingText = trimmed;
                }
            }
            if (headingText == null) {
                continue;
            }
            String base = slug(headingText);
            if (!seen.containsKey(base)) {
                seen.put(base, 0);
            }
            String result = base;
            while (seen.containsKey(result)) {
                int n = seen.get(base) + 1;
                seen.put(base, n);
                result = base + "-" + n;
            }
            seen.put(result, 0);
            set.add(result);
        }
        return set;
    }

    public static String slug(String text) {
        String s = text.toLowerCase(Locale.ROOT);
        s = s.replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
        s = s.replaceAll("[`*_~]", "");
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == '-' || c == '_') {
                sb.append(c);
            } else if (Character.isWhitespace(c)) {
                sb.append('-');
            }
        }
        String out = sb.toString().replaceAll("-+", "-").replaceAll("^-|-$", "");
        return out;
    }

    private static String percentDecode(String value) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c == '%' && i + 3 <= value.length()) {
                String hex = value.substring(i + 1, i + 3);
                try {
                    out.append((char) Integer.parseInt(hex, 16));
                    i += 3;
                    continue;
                } catch (NumberFormatException ignored) {
                    // Keep the literal percent sequence.
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }
}
