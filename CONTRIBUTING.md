# Contributing to Kotlin AutoMapper

Bug reports, documentation improvements, and focused code changes are welcome. For substantial behavior or API changes, discuss the proposed source models, mapping declaration, and generated result in an [issue](https://github.com/jacksever/kotlin-automapper/issues) first.

The [contributor guide](docs/contributing.md) covers bug reports, test placement, code organization, documentation previews, and pull requests. Participation follows the [Code of Conduct](CODE_OF_CONDUCT.md). Report vulnerabilities through the [security policy](SECURITY.md).

## Run focused checks

Use the checked-in Gradle wrapper and a build JDK compatible with Gradle, Kotlin, and KSP. The [CI workflow](.github/workflows/build-and-test.yml) records the JDK used for project verification:

```shell
./gradlew :sample:jvmTest :automapper:processor:test
```

Keep generated mapper behavior tests in `sample/src/jvmTest`, grouped by feature with their model fixtures and mapper declarations. Follow the [test organization and style guide](sample/src/jvmTest/README.md), including `Given / When / Then` and named arguments. Use isolated sources in the processor diagnostic tests for expected processing failures. Add a regression test for changed behavior.

CI also runs `./gradlew check` and `./gradlew checkLegacyAbi`. Update ABI files only for intentional public API changes. Available platform checks depend on your host and tooling.

## Preview documentation

```shell
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r docs/requirements.txt
zensical serve
```

Open `http://localhost:8000/`. Validate the site with `zensical build --clean --strict` before submitting documentation changes. The same pinned dependency is used by checks and deployment workflows.
