# Building mcRust from Source

## Prerequisites

- **JDK 25** (Temurin or OpenJDK)
- **Rust stable toolchain** with Cargo
- **Gradle 9.4+** (or use the included `gradlew` wrapper)

## Step 1: Compile the Native Rust Library

```bash
cd mcrust-native
cargo test
cargo build --release
```

This produces `libmcrust_native.so` in `mcrust-native/target/release/`.

## Step 2: Copy the Native Library to Mod Resources

Copy the compiled shared library to the appropriate platform directory:

```bash
# On Linux:
mkdir -p src/main/resources/natives/linux-x86_64
cp mcrust-native/target/release/libmcrust_native.so src/main/resources/natives/linux-x86_64/

# On Windows:
mkdir src\main\resources\natives\windows-x86_64
copy mcrust-native\target\release\mcrust_native.dll src\main\resources\natives\windows-x86_64\

# On macOS:
mkdir -p src/main/resources/natives/macos-x86_64
cp mcrust-native/target/release/libmcrust_native.dylib src/main/resources/natives/macos-x86_64/
```

## Step 3: Build the Mod JARs

```bash
./gradlew build
```

The build produces these JARs.

| JAR | Location | Purpose |
|---|---|---|
| `mcRust-0.3.0.jar` | `build/libs/` | Combined engine and benchmark client |
| `mcRust-engine-0.3.0.jar` | `mcRust-engine/build/libs/` | Native engine: Panama FFM bridge, batched entity culling, rendering settings |
| `mcRust-tester-0.3.0.jar` | `mcRust-tester/build/libs/` | Benchmark client: `/mcrust benchmark` commands |

Install the combined JAR on its own, or install the standalone engine with the optional benchmark tester.

## Client startup without a display

On Linux with Mesa software OpenGL, set `SDL_VIDEODRIVER=offscreen` and `LIBGL_ALWAYS_SOFTWARE=1` in the environment of the regular Fabric client launch. Use Java 25, the Minecraft 26.4 client libraries and assets, and the combined mcRust JAR. Use the same Java preview and native-access flags as the regular client.

The 0.3.0 startup check used this setup to reach the title screen, open Minecraft Options and mcRust Settings, and test the packaged Rust culling bridge inside the running client. It did not benchmark gameplay.

## CI/CD

GitHub Actions (`.github/workflows/build.yml`) automatically builds and tests both native Rust and Java/Fabric components on every push to `dev` or `prod`.
