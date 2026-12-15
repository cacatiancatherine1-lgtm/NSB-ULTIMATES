# NSB-ULTIMATE

An original Minecraft server plugin targeting Leaf 26.3.

## Requirements

- Leaf 26.3 server
- Java 25
- Maven 3.9+ (for local builds)

## Build

Run:

```bash
mvn -B clean package
```

The plugin JAR is created at:

```
target/NSB-ULTIMATE.jar
```

## Commands

- `/nsb` — show the plugin help
- `/nsb reload` — reload the plugin configuration

## Permissions

- `nsb.admin` — access the plugin command (default: operators)

## Compatibility

The project compiles against the Leaf 26.3 API. The API dependency is provided by the server and is not bundled into the plugin JAR.
