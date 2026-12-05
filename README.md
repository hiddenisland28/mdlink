# mdlink

`mdlink` is a small, dependency-free (at runtime) Java command-line tool that
scans Markdown files for broken links. It checks:

- **Local file links** – the referenced file must exist.
- **Anchors / fragments** – `#heading` targets must match a heading in the
  target file (GitHub-style slug matching).
- **Remote links** – optionally, with `--remote`, HTTP(S) URLs are requested
  and considered broken when they do not return a 2xx/3xx status.

Broken links are reported as `file:line: link (reason)`.

## Requirements

- Java 17+
- Maven 3.8+ (for building)

## Build

```sh
mvn -q test
mvn -q package
```

## Run

```sh
# Check a single file
java -jar target/mdlink-0.1.0.jar README.md

# Check a directory recursively
java -jar target/mdlink-0.1.0.jar docs/

# Or via Maven
mvn -q exec:java -Dexec.args="docs/ --remote"
```

## Options

| Option | Description |
|--------|-------------|
| `-h`, `--help` | Show help and exit |
| `--remote` | Also check HTTP(S) links |
| `--quiet` | Suppress the "no broken links" message |
| `--format text\|json` | Output format (default `text`) |
| `--root DIR` | Base directory for root-relative (`/...`) links |

## Examples

```sh
$ java -jar target/mdlink-0.1.0.jar examples/
examples/guide.md:4: missing.md (file not found: .../missing.md)
examples/guide.md:5: other.md#nope (anchor not found: #nope)

2 broken link(s).
```

Exit code is `1` when broken links are found, `0` otherwise, and `2` on usage
errors, which makes `mdlink` suitable for CI.

## Tests

```sh
mvn test
```

## License

MIT
