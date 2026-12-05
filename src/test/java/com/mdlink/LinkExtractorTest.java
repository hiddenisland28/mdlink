package com.mdlink;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkExtractorTest {

    @Test
    void extractsInlineLinks() {
        String md = "# Title\nSee [foo](a.md) and ![img](img.png)\n";
        List<LinkExtractor.Link> links = LinkExtractor.extract(md);
        assertEquals(2, links.size());
        assertEquals("a.md", links.get(0).target);
        assertEquals("img.png", links.get(1).target);
        assertTrue(links.get(1).image);
    }

    @Test
    void resolvesReferences() {
        String md = "See [foo][ref]\n\n[ref]: target.md\n";
        List<LinkExtractor.Link> links = LinkExtractor.extract(md);
        assertEquals(1, links.size());
        assertEquals("target.md", links.get(0).target);
    }

    @Test
    void fragmentOnly() {
        String md = "[top](#intro)\n";
        List<LinkExtractor.Link> links = LinkExtractor.extract(md);
        assertEquals(1, links.size());
        assertEquals("#intro", links.get(0).target);
    }

    @Test
    void ignoresFencedCodeBlocks() {
        String md = "```\n[bad](missing.md)\n```\n[good](other.md)\n";
        List<LinkExtractor.Link> links = LinkExtractor.extract(md);
        assertEquals(1, links.size());
        assertEquals("other.md", links.get(0).target);
    }

    @Test
    void ignoresInlineCode() {
        String md = "See `[bad](missing.md)` and [good](other.md)\n";
        List<LinkExtractor.Link> links = LinkExtractor.extract(md);
        assertEquals(1, links.size());
        assertEquals("other.md", links.get(0).target);
    }
}
