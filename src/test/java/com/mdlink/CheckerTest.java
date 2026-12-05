package com.mdlink;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckerTest {

    @TempDir
    Path tmp;

    @Test
    void detectsMissingFile() throws Exception {
        Path md = tmp.resolve("a.md");
        Files.writeString(md, "Link [x](missing.md)\n");
        CliOptions opts = new CliOptions();
        Checker checker = new Checker(opts);
        List<Checker.Issue> issues = checker.checkAll(List.of(md));
        assertEquals(1, issues.size());
        assertTrue(issues.get(0).reason.contains("not found"));
    }

    @Test
    void passesExistingFile() throws Exception {
        Path other = tmp.resolve("b.md");
        Files.writeString(other, "# Hi\n");
        Path md = tmp.resolve("a.md");
        Files.writeString(md, "Link [x](b.md)\n");
        CliOptions opts = new CliOptions();
        Checker checker = new Checker(opts);
        List<Checker.Issue> issues = checker.checkAll(List.of(md));
        assertTrue(issues.isEmpty());
    }

    @Test
    void detectsMissingAnchor() throws Exception {
        Path other = tmp.resolve("b.md");
        Files.writeString(other, "# Hi\n");
        Path md = tmp.resolve("a.md");
        Files.writeString(md, "Link [x](b.md#nope)\n");
        CliOptions opts = new CliOptions();
        Checker checker = new Checker(opts);
        List<Checker.Issue> issues = checker.checkAll(List.of(md));
        assertEquals(1, issues.size());
        assertTrue(issues.get(0).reason.contains("anchor"));
    }

    @Test
    void fragmentInSameFile() throws Exception {
        Path md = tmp.resolve("a.md");
        Files.writeString(md, "# Intro\n\nLink [x](#intro)\nLink [y](#nope)\n");
        CliOptions opts = new CliOptions();
        Checker checker = new Checker(opts);
        List<Checker.Issue> issues = checker.checkAll(List.of(md));
        assertEquals(1, issues.size());
    }

    @Test
    void ignoresNonFileSchemes() throws Exception {
        Path md = tmp.resolve("a.md");
        Files.writeString(md, "[mail](mailto:a@example.com)\n[tel](tel:+123456)\n");
        CliOptions opts = new CliOptions();
        Checker checker = new Checker(opts);
        List<Checker.Issue> issues = checker.checkAll(List.of(md));
        assertTrue(issues.isEmpty());
    }

    @Test
    void detectsSetextHeadingAnchor() throws Exception {
        Path md = tmp.resolve("a.md");
        Files.writeString(md, "Intro\n=====\n\n[x](#intro)\n[y](#nope)\n");
        CliOptions opts = new CliOptions();
        Checker checker = new Checker(opts);
        List<Checker.Issue> issues = checker.checkAll(List.of(md));
        assertEquals(1, issues.size());
        assertTrue(issues.get(0).reason.contains("anchor"));
    }
}
