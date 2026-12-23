# mcRust

mcRust is a native-accelerated Fabric performance mod for Minecraft: Java Edition 26.4. It uses Java 25 Project Panama (Foreign Function & Memory API) to run a batched entity frustum culling pre-pass in Rust.

mcRust brings native execution speeds to the standard Fabric modding ecosystem without requiring an external launcher or standalone client.

---

## Monitor refresh pacing

Set **Max Framerate** to **Unlimited** and turn **VSync** off. During focused gameplay, mcRust skips rendering between refresh deadlines while the client continues processing events, mouse movement, and scheduled ticks. It checks the active display mode once a second. Menus, background windows, unknown refresh rates in auto mode, and explicit frame limits use vanilla rendering.

Open **Options → mcRust Settings** to configure rendering and culling. Run `/mcrust renderfps` to check the saved render limit.
With Mod Menu installed, open Mods, select mcRust or mcRust Engine, and choose Configure to edit the same settings.

| Command | Effect |
| --- | --- |
| `/mcrust renderfps 60` | Render at up to 60 FPS or the active refresh rate, whichever is lower. Accepts 1–1000. |
| `/mcrust renderfps auto` | Follow the active monitor (default). |
| `/mcrust renderfps off` | Restore vanilla rendering. |

Changes apply immediately and persist in `config/mcrust/client.properties`. An existing `renderfps.txt` is read on first use. A numeric limit still works if Minecraft cannot detect the display mode. Minecraft 26.4 uses the main render target for presentation even without shader packs. The legacy `fboEnable` setting has no effect.

F3 shows rendered FPS and an estimated capacity during gameplay. Capacity uses the slower of the recent CPU render and GPU frame times, excluding frame pacing and display presentation waits. The estimate depends on the current scene and does not include all game simulation work. F3 shows capacity unavailable while timing samples are missing or stale.

The uncapped loop can increase CPU usage. Use a manual frame limit or VSync to disable pacing.

## Rendering optimizations

- **Rust section visibility** computes occlusion connections during chunk compilation. Minecraft handles sparse and solid sections and falls back to its own resolver if the native symbol is unavailable. Set `-Dmcrust.disableNativeSectionVisibility=true` to compare against the Java path.

- **Rust entity culling** controls the batched frustum pre-pass. Vanilla handles the remaining visibility checks and serves as the fallback when the native library is unavailable.
- **Experimental chunk mesher** is covered by Rust and Java bridge tests. Minecraft still uses its regular terrain mesh builder.
- **Entity shadow distance** limits vanilla entity shadows to 4–16 blocks. The default of 16 preserves vanilla behavior. Near shadows, terrain textures, and entity models keep their existing quality. Minecraft's own Mipmap Levels setting remains in Video Settings.

Install one engine variant. Choose the combined `mcRust` JAR on its own or `mcRust-engine` with the optional `mcRust-tester` JAR. Remove an older engine variant from your mods folder when switching.

## Two Separate Mod JARs

mcRust ships as two independent Fabric mods:

| JAR | Purpose |
|---|---|
| `mcRust-engine-0.4.0.jar` | Native engine: Panama FFM bridge, batched entity culling, rendering settings |
| `mcRust-tester-0.4.0.jar` | Benchmark client: `/mcrust benchmark` commands for timed FPS testing with per-tick sampling |

Install both for full functionality, or install only `mcRust-engine` if you just want native optimizations without the benchmark command.

---

## Benchmark Results

mcRust performance varies significantly by graphics API. Benchmarks ran for 30 seconds (600 ticks) on a fixed path on an AMD PRO A6-7350B R5 (2 cores @ 3.00 GHz), 3.71 GiB RAM, Arch Linux:

| Configuration | Avg FPS | Min FPS | Max FPS | vs Vanilla Same API |
|---|---|---|---|---|
| mods+vulkan | 51.48 | 36 | 60 | +23% |
| nomods+vulkan | 41.85 | 34 | 54 | baseline |
| nomods+opengl | 42.18 | 29 | 54 | baseline |
| mods+opengl | 38.92 | 30 | 48 | -7.8% |

**Key finding:** mcRust improves FPS by 23% on Vulkan but reduces FPS by 7.8% on OpenGL. Vanilla performs identically on both APIs (~42 FPS), confirming the difference is caused by mcRust's interaction with each graphics API, not the benchmark methodology.

**Recommendation:** Use `mcRust-engine` with Vulkan. On OpenGL, vanilla performs better—do not install mcRust-engine if you run OpenGL.

See [docs/architecture/ADR-001-benchmark-results.md](docs/architecture/ADR-001-benchmark-results.md) for the full architecture decision record.

See [docs/architecture/benchmark-results.md](docs/architecture/benchmark-results.md) for full benchmark documentation including device specs.

---

## Documentation

Detailed technical documentation is available in the `docs/` directory:

- **[Benchmark Results](docs/architecture/benchmark-results.md)** — Full benchmark data, device specifications, methodology, and results across all four configurations (mods/vanilla × Vulkan/OpenGL).
- **[Architecture Decision Record: Benchmark Results](docs/architecture/ADR-001-benchmark-results.md)** — Decision rationale for shipping mcRust-engine as a Vulkan-recommended mod with an OpenGL warning.
- [Native Batched Entity Culling Integration](docs/architecture/native-entity-culling.md) — How the native batched entity culling pre-pass integrates with Minecraft's entity extraction loop.
- [Project Panama FFM Bridge Design](docs/architecture/panama-ffm-bridge.md) — How the Java-to-Rust Foreign Function & Memory bridge works.

---

## Benchmark Mod (`/mcrust benchmark`)

Run a timed benchmark with per-tick FPS sampling:

1. Stand where you want the benchmark to begin and run `/mcrust benchmark start <seconds>` (default 30 seconds).
2. mcRust moves the player forward 0.1 blocks per tick along a fixed path and samples FPS every tick.
3. Results are written to `config/mcrust/benchmark-<timestamp>.csv`.
4. Run `/mcrust benchmark stop` to end early, or wait for the duration to complete.
5. Run `/mcrust benchmark status` to check progress.

Compare the CSV across configurations (vanilla, modded, Vulkan, OpenGL) using the same world seed and starting area.

### Toggle Optimizations Mid-Benchmark

- `/mcrust benchmark toggle native` — Native engine on/off
- `/mcrust benchmark toggle culling` — Entity culling on/off
- `/mcrust benchmark toggle meshing` — Chunk meshing on/off

---

## Vanilla-Compatible Benchmark Datapack

Run the same controlled path test on vanilla Minecraft (no mod required):

1. Copy `datapacks/mcrust_benchmark/` into your world's `datapacks/` folder.
2. Reload datapacks (`/reload`) or restart the world.
3. Stand where you want the benchmark to begin and run `/function mcrust:benchmark_start`.
4. The player moves +0.5 blocks along X each tick (same fixed path as before).
5. Run `/function mcrust:benchmark_stop` to end and see the tick count.

Compare results across vanilla, modded, and Vulkan configurations using the same world seed and starting area.

---

## Building

This project supports automated builds via GitHub Actions (`.github/workflows/build.yml`) and GitLab CI/CD (`.gitlab-ci.yml`). The pipelines test native Rust crates, stage compiled `.so` binaries, and compile both Fabric mod jars. Built artifacts are published on every push.

For local build instructions, see **[docs/build-from-source.md](docs/build-from-source.md)**.
## License and Attribution

Distributed under the [Dev Personal Public License 1.0 (DPPL-1.0)](LICENSE). The license covers private use, public attribution and redistribution, and separate paid licensing for commercial use. [Published license](https://bitz.is-a.dev/licensepublic)

Originally developed by Dev Borah (bitzzdev). [Official website](https://bitz.is-a.dev/)
