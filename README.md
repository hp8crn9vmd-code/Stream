<p align="center"><img src="docs/brand/stream-icon-512.png" width="128" alt="Stream"></p>

# Stream

Android phone app that drives a Baidu CarLife head unit — desktop mode only, no Android Auto.
Built on the CarLife core of [headswap](https://github.com/YegorkaPomidorka/headswap).

> **Status:** STEP 1 — repository scaffold + CarLife core moved. The app screen is a placeholder.

## Layout

| Module | Package | What |
|---|---|---|
| `:core` | `com.stream.carlife` | CarLife protocol, handshake, credentials, USB transport — moved from headswap, logic unchanged |
| `:app` | `com.stream.app` | The Stream app (UI, connection, desktop) — being built step by step |

## Rules for `:core`

The CarLife protocol, handshake and credentials are **not edited** in this repo.
`tools/verify-core.sh` checks every core file against headswap at the pinned commit
and runs in CI on every push. See [docs/CORE_PROVENANCE.md](docs/CORE_PROVENANCE.md).

## Build

```bash
./gradlew :core:testDebugUnitTest   # protocol / handshake / transport tests
./gradlew :app:assembleDebug
```

Languages: English, العربية.

## License

GPL-3.0 — see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).

---

### بالعربية

**Stream** تطبيق هاتف يشغّل شاشات Baidu CarLife بوضع سطح المكتب فقط (بدون Android Auto).
النواة (`:core`) منقولة من headswap دون أي تعديل على البروتوكول أو المصافحة أو بيانات الاعتماد،
ويتحقق `tools/verify-core.sh` من ذلك تلقائياً في كل رفع.
