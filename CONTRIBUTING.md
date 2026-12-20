# Contributing to Kotlin AutoMapper

Bug reports, documentation improvements, and focused code changes are welcome. For substantial behavior or API changes, discuss the proposed source models, mapping declaration, and generated result in an [issue](https://github.com/jacksever/kotlin-automapper/issues) first.

The [contributor guide](docs/contributing.md) covers bug reports, test placement, code organization, documentation previews, and pull requests. Participation follows the [Code of Conduct](CODE_OF_CONDUCT.md). Report vulnerabilities through the [security policy](SECURITY.md).

## Run focused checks

Use the checked-in Gradle wrapper and a build JDK compatible with Gradle, Kotlin, and KSP. The [CI workflow](.github/workflows/build-and-test.yml) records the JDK used for project verification:

```shell
./gradlew :sample:jvmTest :automapper:processor:test
```

Keep portable mapper behavior checks in `sample/src/integrationTest`, grouped by feature. Put their model, mapper, and converter declarations in matching packages under `sample/src/testFixtures`; the sample processes those shared main fixtures once, and all test runtimes use the generated output. Follow the [test organization and style guide](sample/README.md#write-a-behavior-test), including `Given / When / Then` and named arguments. Use isolated sources in the processor diagnostic tests for expected processing failures. Add a regression test for changed behavior.

The main CI job runs `./gradlew build check` and `./gradlew checkKotlinAbi` on Apple Silicon macOS, including JVM, JS/Node.js, iOS Simulator, and macOS tests. Use `./gradlew clean build checkKotlinAbi` for the same full local verification. See the [sample guide](sample/README.md#run-the-automated-checks) for source sets, focused commands, and Xcode setup. Update ABI files only for intentional public API changes. Available platform checks depend on your host and tooling.

## Preview documentation

```shell
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r docs/requirements.txt
zensical serve
```

Open `http://localhost:8000/`. Validate the site with `zensical build --clean --strict` before submitting documentation changes. The same pinned dependency is used by checks and deployment workflows.
