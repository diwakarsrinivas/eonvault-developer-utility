# Eonvault Developer Utility

[![CI](https://github.com/diwakarsrinivas/eonvault-developer-utility/actions/workflows/ci.yml/badge.svg)](https://github.com/diwakarsrinivas/eonvault-developer-utility/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

A plugin for IntelliJ-based IDEs that converts and validates JSON and YAML and summarizes log files, without sending your data anywhere.

## Features

Find the commands under **Tools > Eonvault Developer Utility**. Each one works on the selected text, or on the whole open file if nothing is selected.

| Command | What it does |
| --- | --- |
| Convert Structured Data | Turns JSON into YAML, or YAML into JSON, and opens the result in a new tab |
| Validate Structured Data | Checks JSON or YAML and reports the line and column of the first error |
| Analyze Logs | Counts log levels, exceptions, and repeated messages, and opens a report in a new tab |

Good to know:

- The format comes from the file extension, or from the text itself in other files.
- Conversion keeps key order and number precision. Comments are not kept, and YAML anchors are expanded.
- Conversion stops with an error instead of losing data, for example on duplicate keys or custom YAML tags such as `!Ref`.

## Installation

You need an IntelliJ-based IDE, version 2024.3 or later.

1. Download the plugin zip from the [Releases page](https://github.com/diwakarsrinivas/eonvault-developer-utility/releases). Don't unpack it.
2. In the IDE, open **Settings > Plugins**, click the gear icon, and choose **Install Plugin from Disk...**
3. Select the zip and restart the IDE if it asks.

## Development

You need JDK 21. The first build downloads the IntelliJ SDK, which is about 1 GB.

```sh
./gradlew test          # run the tests
./gradlew check         # tests and lint
./gradlew ktlintFormat  # fix formatting
./gradlew runIde        # start a test IDE with the plugin installed
./gradlew buildPlugin   # package the plugin into build/distributions
```

On Windows, use `gradlew.bat`.

To release, set `version` in `build.gradle.kts`, then push a matching tag such as `v0.1.0`. GitHub Actions builds the plugin and publishes the release.

## Contributing

Bug reports and pull requests are welcome in [Issues](https://github.com/diwakarsrinivas/eonvault-developer-utility/issues). Please run `./gradlew check` before you open a pull request.

## License

[Apache License 2.0](LICENSE)
