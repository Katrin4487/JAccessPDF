# Contributing to JAccessPDF

Thanks for considering it. This is a small project maintained by one person, so
every bit of help genuinely moves it forward.

## What is most useful right now

**Java experience is not the only thing needed here.** Two kinds of
contributions are equally welcome:

- **Code** — bug fixes, new document elements, better error messages, tests,
  performance work on the generator.
- **Accessibility expertise** — if you work with PDF/UA, screen readers or
  audits: tell me where the library produces technically valid but practically
  unusable output. That feedback is hard to get and worth more than it looks.
  An issue describing a real-world document that does not work is a perfectly
  good contribution.

Documentation fixes, typos and unclear wording in the
[docs](https://jaccesspdf.fkkaiser.de/) count too.

## Before you start

For anything beyond a typo, please open an issue first. The API is still in
beta and some areas are mid-redesign — a quick conversation saves you from
building something that collides with work already in progress.

## Building

You need **JDK 21 or newer**. The build is plain Maven, no extra setup:

```bash
mvn clean install
```

That builds all modules into your local repository. To skip the test suite
while iterating:

```bash
mvn clean install -DskipTests
```

## Before opening a pull request

CI runs `mvn -B -ntp verify` on **JDK 21 and JDK 25**. Run the same thing
locally and you will not be surprised:

```bash
mvn -B -ntp verify
```

`verify` does more than `test`: it also checks the license headers and builds
the javadoc and sources jars. A missing header or a broken javadoc comment
fails the build, so run it before pushing rather than after.

Pull requests go against `master`.

## Project layout

| Module | Contents |
|---|---|
| `api` | Public entry point: `PdfGenerationFacade`, `SimpleDocumentBuilder` |
| `model` | Document model: elements, styles, fonts, configuration |
| `generator` | Document model to tagged XSL-FO |
| `processor` | Reads documents, style sheets and fonts from JSON |
| `postprocessor` | Merging, encryption, form filling |
| `markdown` | Markdown to document model |
| `bundle` | Externalized text bundles and templating |
| `validation` | Optional veraPDF validation, deliberately separate |

`validation` is kept out of the default dependency tree on purpose: veraPDF is
GPLv3/MPLv2 dual-licensed, and JAccessPDF stays Apache-2.0 with no copyleft
attached for anyone who does not explicitly ask for it. Please keep it that
way — no veraPDF imports outside that module.

## One principle worth knowing

The library must never make a document *look* compliant when it is not.
Silently filling a missing alt text or language with a placeholder would make
validators happy and users miserable. That is what `StrictnessMode` exists for:
fill and log (`WARN`), fail loudly (`STRICT`), or fill silently (`LENIENT`) if
someone explicitly asks for it.

If a change would paper over missing information by default, it is going in the
wrong direction — see [Scope and
Limits](https://jaccesspdf.fkkaiser.de/docs/scope-and-limits).

## Reporting a bug

A failing document beats a description. Useful reports include:

- the Java version and JAccessPDF version
- a minimal code snippet that reproduces it
- what you expected and what you got — and, for accessibility issues, which
  checker or screen reader showed the problem

## License

By contributing you agree that your contribution is licensed under the
Apache License 2.0, like the rest of the project.
