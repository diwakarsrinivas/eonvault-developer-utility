# Changelog

What changed for users in each version, newest first.

## 0.1.1 (2026-12-31)

First version for JetBrains Marketplace. The commands work the same as in 0.1.0.

- The plugin is signed, so IDEs can check that it hasn't been changed.
- The plugin page links to the source code and to the place to report problems.

## 0.1.0 (2026-12-31)

First version, for JetBrains IDEs from 2023.1 onwards.

- **Open File…** opens a `.json`, `.yaml`, `.yml`, or `.log` file in the editor.
- **Convert Structured Data** turns JSON into YAML and YAML into JSON. It keeps key order and number precision, and stops with an error instead of losing data.
- **Validate Structured Data** reports the line and column of the first error, and recognizes plain text that isn't JSON or YAML.
- **Analyze Logs** summarizes log levels, exceptions, and repeated messages.
- The commands are in the **Eonvault** panel in the right side bar and under **Tools > Eonvault Developer Utility**.
