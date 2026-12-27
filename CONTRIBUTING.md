# Contributing to Kotlin AutoMapper

Bug reports, documentation improvements, and focused code changes are welcome. For substantial behavior or API changes, discuss the proposed source models, mapping declaration, and generated result in an [issue](https://github.com/jacksever/kotlin-automapper/issues) first.

The [contributor guide](docs/contributing.md) covers bug reports, test placement, code organization, documentation previews, and pull requests. Participation follows the [Code of Conduct](CODE_OF_CONDUCT.md). Report vulnerabilities through the [security policy](SECURITY.md).

## Run focused checks

Use **JDK 21** and the checked-in Gradle wrapper to match [CI](.github/workflows/build-and-test.yml). The build conventions target Java 17 for the processor and Java 8 for JVM annotations. Run the focused checks from the repository root.

```shell
./gradlew :sample:jvmTest :automapper:processor:test
```

Add a regression test when behavior changes. Choose the suite by what you want to verify.

- **Generated behavior.** Put assertions in `sample/src/integrationTest` and declarations in the matching feature package under `sample/src/testFixtures`. All four test runtimes share the generated code. Follow the [test conventions](sample/README.md#write-a-behavior-test) for named arguments and `Given / When / Then`.
- **Processor errors and warnings.** Use an isolated Kotlin source in the [processor diagnostic tests](sample/README.md#test-processor-diagnostics).

CI runs `./gradlew build check` and `./gradlew checkKotlinAbi` on Ubuntu, including the processor, JVM, and JS/Node.js tests. To include iOS Simulator and macOS tests, run `./gradlew clean build checkKotlinAbi` on a Mac with Xcode configured. See the [sample guide](sample/README.md#run-the-automated-checks) for focused commands and Xcode setup. Update ABI files only for intentional public API changes.

[CodeQL](.github/workflows/code-scanning.yml) compiles JVM sources on Linux. Wrapper validation, documentation, release preparation and publication also run on Linux. Apple runtime checks run locally on a Mac.

## Preview documentation

```shell
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r docs/requirements.txt
zensical serve
```

Open `http://localhost:8000/`. Validate the site with `zensical build --clean --strict` before submitting documentation changes. The same pinned dependency is used by checks and deployment workflows.
