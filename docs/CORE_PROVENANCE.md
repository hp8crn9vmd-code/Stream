# CarLife core provenance

Source: `YegorkaPomidorka/headswap` @ `248db6baedcf70531115d5008d04598f4f74d402`
Path prefix: `.../headswap/`

Package mapping (the only edit in whole files):

- `com.yegorkapomidorka.headswap` → `com.stream.carlife`
- `com.yegorkapomidorka.headswap.link` → `com.stream.carlife.link`
- `com.yegorkapomidorka.headswap.aa.*` (pure types only) → `com.stream.carlife.types`

| Stream file | From | Change |
|---|---|---|
| `core/.../carlife/Protocol.kt` | `.../headswap/Protocol.kt` | package/imports only |
| `core/.../carlife/Proto.kt` | `.../headswap/Proto.kt` | package only |
| `core/.../carlife/Handshake.kt` | `.../headswap/Handshake.kt` | package/imports only (HuAuth credentials byte-identical) |
| `core/.../carlife/ProtocolHandshake.kt` | `.../headswap/ProtocolHandshake.kt` | package only; GPL attribution line kept |
| `core/.../carlife/link/StreamTransport.kt` | `.../headswap/link/StreamTransport.kt` | package/imports only |
| `core/.../carlife/link/CarTransport.kt` | `.../headswap/link/CarTransport.kt` | package only |
| `core/.../carlife/CrashLog.kt` | `.../headswap/CrashLog.kt` | package only |
| `core/.../carlife/AppLog.kt` | `.../headswap/AppLog.kt` | package + log tag/file name renamed to Stream (R3); not protocol |
| `core/.../carlife/types/CarlifeMediaInfo.kt` | `.../headswap/aa/AaMeta.kt` | class slice; toString uses BlobInfo.describe (was AaMeta.blobInfo) |
| `core/.../carlife/types/NaviTurnInfo.kt` | `.../headswap/aa/AaMeta.kt` | class slice, verbatim |
| `core/.../carlife/types/NaviField6.kt` | `.../headswap/aa/AaMeta.kt` | enum slice, verbatim |
| `core/.../carlife/types/BlobInfo.kt` | `.../headswap/aa/AaMeta.kt` | AaMeta.blobInfo → BlobInfo.describe, body verbatim |
| `core/.../carlife/types/DrainMeter.kt` | `.../headswap/aa/VideoPacing.kt` | class slice, verbatim |
| `core/.../carlife/types/FpsSetting.kt` | `.../headswap/aa/FpsSetting.kt` | enum slice, verbatim (FrameGate left behind) |

Strings `fps_*` (English + Arabic) copied from `res/values{,-ar}/strings_settings.xml` into `core/src/main/res/`.

## Tests moved with the core

| Test | Change |
|---|---|
| `ProtocolHandshakeTest.kt` | package only |
| `ProtocolTest.kt` | package; `AaBridgeCore.PIONEER_RM56_MAX_FPS` → local constant `10` (same value) |
| `link/TransportTest.kt` | StreamTransport section only; InnerCodec / Tcp6 / MultiSocket / WLog parts left out |

## Left out on purpose

- Everything Android Auto (`aa/` bridge, AAP, TLS, head-unit certificates) — R2.
- `CarLifeSession.kt`, `BridgeService.kt` — glue tied to the AA bridge; split and rebuilt in STEP 3–4.
- `MultiSocketTransport.kt` (CarLife over Wi-Fi sockets), `DongleListener.kt`, `link/bt`, `link/wifi`, `link/box`.
- `pc-headunit/`, `tools/`, `smartbox/`, `dongle` module — R6.

## Verify

```bash
tools/verify-core.sh            # clones headswap at the pinned commit and compares
tools/verify-core.sh ../headswap  # or use an existing checkout
```
