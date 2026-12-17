# Vellum version

Vellum is one mod for one Minecraft version: **1.21.11**. It ships as one jar.

| Minecraft | Jar | Java | Loader floor | Fabric API |
| --- | --- | --- | --- | --- |
| 1.21.11 | `vellum-1.0.0.jar` | 21 | 0.19.5 | 0.141.7+1.21.11 |

`dist/` contains exactly this jar plus `manifest.json`. The jar metadata declares
`minecraft: ~1.21.11`, `java: >=21`, `fabricloader: >=0.19.5` and a `fabric-api` dependency.
`tools/collect-dist.sh` rebuilds `dist/` from `build/libs/vellum-1.0.0.jar` and fails if the jar,
metadata, entrypoint class, assets or licences do not match.

## Build

```bash
cd vellum
JAVA_HOME=/path/to/jdk-25 ./gradlew build
sh tools/collect-dist.sh
```

The root build runs the 39-test suite and produces `build/libs/vellum-1.0.0.jar`. The mod jar
targets Java 21.

## What is not covered

- Other Minecraft versions: this mod is built for 1.21.11 only.
- In-game rendering, key conflicts, sound balance and live-server behavior are not verified.
  There is no Minecraft account or display in this environment. The shipped jar is compiled,
  tested and metadata-checked.
