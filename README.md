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
- `/shop` — open the Java Edition Quick Shop dialog (buy-only; requires Vault and a compatible economy provider)

## Quick Shop

The Quick Shop uses the Leaf/Paper Dialog API and reads products from `quick-shop.items` in `config.yml`. It supports buying only; there is no sell option. A Vault-compatible economy provider is required for purchases.

## Permissions

- `nsb.admin` — access the plugin command (default: operators)

## Compatibility

The project compiles against the Leaf 26.3 API. The API dependency is provided by the server and is not bundled into the plugin JAR.
