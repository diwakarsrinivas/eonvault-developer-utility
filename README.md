# Eonvault Developer Utility

[![CI](https://github.com/diwakarsrinivas/eonvault-developer-utility/actions/workflows/ci.yml/badge.svg)](https://github.com/diwakarsrinivas/eonvault-developer-utility/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

A plugin for JetBrains IDEs that converts and validates JSON and YAML and summarizes log files, without sending your data anywhere.

## Features

Click the **Eonvault** icon in the right side bar, or use **Tools > Eonvault Developer Utility**. If the icon is hidden, open **View > Tool Windows > Eonvault**. Convert, Validate, and Analyze work on the selected text, or on the whole open file if nothing is selected.

| Command | What it does |
| --- | --- |
| Open File… | Lets you pick a `.json`, `.yaml`, `.yml`, or `.log` file and opens it in the editor |
| Convert Structured Data | Turns JSON into YAML, or YAML into JSON, and opens the result in a new tab |
| Validate Structured Data | Checks JSON or YAML and reports the line and column of the first error |
| Analyze Logs | Counts log levels, exceptions, and repeated messages, and opens a report in a new tab |

![A JSON file next to the YAML it was converted to](docs/screenshots/2-convert.png)

![A log file next to its analysis report](docs/screenshots/4-logs.png)

### Try it

1. In the Eonvault panel, click **Open File…** and pick a JSON file such as this one:

   ```json
   {"name": "orders", "ports": [8080, 8443], "enabled": true}
   ```

2. Click **Convert Structured Data**. The YAML version opens in a new tab, and your file stays as it was:

   ```yaml
   name: orders
   ports:
   - 8080
   - 8443
   enabled: true
   ```

Good to know:

- The format comes from the file extension, or from the text itself in other files.
- Conversion keeps key order and number precision. Comments are not kept, and YAML anchors are expanded.
- Conversion stops with an error instead of losing data, for example on duplicate keys or custom YAML tags such as `!Ref`.
- Plain text and source code usually get the message "This doesn't look like JSON or YAML."
- **Open File…** shows only the file types above. For a log with another extension, such as `.txt`, open it in the IDE and then run **Analyze Logs**.

## Installation

You need a JetBrains IDE based on the IntelliJ Platform, version 2023.1 or later. Android Studio is not supported.

1. Download the plugin zip from the [Releases page](https://github.com/diwakarsrinivas/eonvault-developer-utility/releases). Don't unpack it.
2. In the IDE, open **Settings > Plugins**, click the gear icon, and choose **Install Plugin from Disk...**
3. Select the zip and restart the IDE if it asks.

See the [changelog](CHANGELOG.md) for what each version contains.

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

To release, set `version` in `build.gradle.kts` and update `CHANGELOG.md`, then push a matching tag such as `v0.1.0`. GitHub Actions builds the plugin and publishes an unsigned zip on the Releases page.

For JetBrains Marketplace, run `./gradlew signPlugin` on a computer that has the signing key, and upload the `-signed.zip` from `build/distributions`.

## Contributing

Bug reports and pull requests are welcome in [Issues](https://github.com/diwakarsrinivas/eonvault-developer-utility/issues). Please run `./gradlew check` before you open a pull request.

## License

[Apache License 2.0](LICENSE)
