---
title: Contributing, testing, and documentation
description: Contribute to Kotlin AutoMapper with reproducible bug reports, focused mapping tests, processor diagnostics, documentation previews, and clear pull requests.
---

# Contributing to Kotlin AutoMapper

Contributions can be a reproducible bug report, a clearer example, a documentation fix, or a code change. Discuss substantial behavior or API changes in an [issue](https://github.com/jacksever/kotlin-automapper/issues) before investing in an implementation.

## Report a bug

Include enough information to reproduce the mapping independently:

- AutoMapper, Kotlin, KSP, Gradle, and Gradle runtime JDK versions.
- Target platform and the source set containing the mapper and its call site.
- Small source and target model declarations.
- The complete mapper annotation and registered converter signatures/implementations.
- Expected behavior, actual generated code or result, and the first relevant build diagnostic.
- A minimal project or test when the issue depends on Gradle/source-set configuration.

Remove credentials and private data. Report security concerns through the repository's [security policy](https://github.com/jacksever/kotlin-automapper/blob/main/SECURITY.md), rather than posting sensitive details in a public issue.

[Open an issue](https://github.com/jacksever/kotlin-automapper/issues/new){ .md-button }

## Propose a feature

Show the input models, the declaration you would like to write, and the generated function you expect. Explain null handling, reverse mapping, generic types, collection semantics, and platform requirements where relevant. This helps separate a generally useful generation rule from application-specific business logic.

## Work on the project

Use the checked-in Gradle wrapper and a build JDK compatible with Gradle, Kotlin, and KSP. The [CI workflow](https://github.com/jacksever/kotlin-automapper/blob/main/.github/workflows/build-and-test.yml) records the JDK used for project verification:

```shell
./gradlew :sample:jvmTest :automapper:processor:test
```

The main CI workflow runs `build check` and public API compatibility validation on Ubuntu, with a separate Ubuntu job for documentation. Processor, JVM, and JS/Node.js tests run in CI. Apple `.klib` compilation without cinterop dependencies can also run through cross-compilation, but Apple executable linking and iOS Simulator/macOS tests are verified locally on a Mac.

To run the full build locally on a Mac with Xcode configured:

```shell
./gradlew build checkKotlinAbi
```

Use the [sample guide](https://github.com/jacksever/kotlin-automapper/blob/main/sample/README.md#run-the-automated-checks) for focused checks and Xcode configuration. CodeQL and documentation jobs remain on Linux. Platform checks depend on host capabilities and installed tooling. Do not interpret a target skipped on your host as having passed. Run `./gradlew updateKotlinAbi` only for an intentional public API change, and include the resulting ABI files for review.

### Testing strategy

| Change                          | Where to test it                                                                                                        |
|---------------------------------|-------------------------------------------------------------------------------------------------------------------------|
| Valid mapping behavior          | `sample/src/integrationTest`: shared assertions; `sample/src/testFixtures`: annotated declarations                      |
| Expected invalid declarations   | Processor mapper, converter, generic, context, and map diagnostic tests: isolated KSP input and diagnostic assertions   |
| Documentation                   | Strict Zensical build, working links/anchors, and a local browser preview                                               |
| Platform integration            | `sample/src/integrationTest` for portable checks; target test source sets for calls from platform code                  |

The [test organization and style guide](https://github.com/jacksever/kotlin-automapper/blob/main/sample/README.md#write-a-behavior-test) lists the feature packages, coverage areas, and conventions for both suites. Use one `Given / When / Then` sequence, named arguments, explicit expected values, and deterministic inputs. Keep KDoc on model declarations and test classes.

For behavior changes, add a regression test showing the old failure and the intended result. Cover both directions only when both are meaningful. Assert null handling, converter selection, generics, or reference semantics when they are part of the change; avoid asserting every formatting detail of generated source.

### Code organization

The annotation module defines the public API. In the processor, collectors read declarations, resolvers handle type/signature decisions, builders produce Kotlin source, and helpers/converters assemble property expressions. Keep a new rule in the appropriate layer and add KDoc where it clarifies its contract.

Follow the surrounding Kotlin style and use descriptive lambda parameter names. Keep processor diagnostics useful to someone who only sees their own models and build output.

## Preview the documentation

From the repository root, create an environment and install the shared documentation dependency:

```shell
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r docs/requirements.txt
zensical serve
```

Open `http://localhost:8000/`. Changes to Markdown are reloaded during development. Before submitting, run:

```shell
zensical build --clean --strict
```

Use [Zensical authoring features](https://zensical.org/docs/authoring/) where they improve comprehension: tabs for alternatives, admonitions for important constraints, and cards for navigation. Keep code examples accurate and avoid claims stronger than the implementation or tests support.

Each content page has a distinct title and description. Preserve existing page URLs and useful anchors, or provide a deliberate migration for links. Keep release version literals in the existing catalog examples in `README.md` and `docs/setup.md`, which the release preparation workflow updates.

The site also generates Markdown copies and an `llms.txt` index through Zensical. These improve access to the documentation as text; they do not guarantee search ranking or recommendations by AI systems.

## Submit a pull request

Create a focused branch from `main`, explain the problem and resulting behavior, and report what you tested. Include documentation updates for user-visible behavior. Keep unrelated refactors out of the change so reviewers can assess its purpose.

Participation follows the [Code of Conduct](code_of_conduct.md). The project is licensed under [Apache 2.0](https://github.com/jacksever/kotlin-automapper/blob/main/LICENSE).
