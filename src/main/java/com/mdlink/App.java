package com.mdlink;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class App {

    public static void main(String[] args) {
        CliOptions opts = parse(args);
        if (opts.help) {
            printHelp();
            return;
        }
        String format = opts.format.toLowerCase(Locale.ROOT);
        if (!format.equals("text") && !format.equals("json")) {
            System.err.println("mdlink: --format must be 'text' or 'json'");
            System.exit(2);
        }
        if (opts.root != null && !Files.isDirectory(opts.root)) {
            System.err.println("mdlink: --root must be an existing directory");
            System.exit(2);
        }
        if (opts.files.isEmpty()) {
            System.err.println("mdlink: no input files or directories given. Use --help.");
            System.exit(2);
        }
        List<Path> mdFiles = collectFiles(opts.files);
        if (mdFiles.isEmpty()) {
            System.err.println("mdlink: no Markdown files found.");
            System.exit(2);
        }
        Checker checker = new Checker(opts);
        List<Checker.Issue> issues = checker.checkAll(mdFiles);
        Report.print(issues, opts.format, opts.quiet);
        if (!issues.isEmpty()) {
            System.exit(1);
        }
    }

    private static CliOptions parse(String[] args) {
        CliOptions o = new CliOptions();
        int i = 0;
        while (i < args.length) {
            String a = args[i];
            switch (a) {
                case "-h":
                case "--help":
                    o.help = true;
                    i++;
                    break;
                case "--remote":
                    o.checkRemote = true;
                    i++;
                    break;
                case "--quiet":
                    o.quiet = true;
                    i++;
                    break;
                case "--format":
                    if (i + 1 >= args.length) {
                        System.err.println("mdlink: --format requires a value");
                        System.exit(2);
                    }
                    o.format = args[++i];
                    i++;
                    break;
                case "--root":
                    if (i + 1 >= args.length) {
                        System.err.println("mdlink: --root requires a value");
                        System.exit(2);
                    }
                    o.root = Path.of(args[++i]);
                    i++;
                    break;
                default:
                    if (a.startsWith("--format=")) {
                        o.format = a.substring("--format=".length());
                        i++;
                    } else if (a.startsWith("--root=")) {
                        o.root = Path.of(a.substring("--root=".length()));
                        i++;
                    } else {
                        o.files.add(a);
                        i++;
                    }
                    break;
            }
        }
        return o;
    }

    private static List<Path> collectFiles(List<String> inputs) {
        List<Path> result = new ArrayList<>();
        for (String in : inputs) {
            Path p = Path.of(in);
            if (Files.isDirectory(p)) {
                try (var stream = Files.walk(p)) {
                    stream.filter(Files::isRegularFile)
                            .filter(x -> {
                                String n = x.getFileName().toString().toLowerCase();
                                return n.endsWith(".md") || n.endsWith(".markdown")
                                        || n.endsWith(".mdown");
                            })
                            .forEach(result::add);
                } catch (Exception e) {
                    System.err.println("mdlink: walk error: " + e.getMessage());
                }
            } else {
                result.add(p);
            }
        }
        result.sort(Comparator.naturalOrder());
        return result;
    }

    private static void printHelp() {
        System.out.println("Usage: mdlink [options] <file-or-dir>...");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  -h, --help          Show this help and exit");
        System.out.println("  --remote            Also check HTTP(S) links");
        System.out.println("  --quiet             Suppress the 'no broken links' message");
        System.out.println("  --format text|json  Output format (default: text)");
        System.out.println("  --root DIR          Base directory for root-relative (/...) links");
    }
}
