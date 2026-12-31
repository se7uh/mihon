# My Changes

## 1. Data Saver

Compress images through [bandwidth-hero-proxy](https://github.com/ayastreb/bandwidth-hero-proxy) or [wsrv.nl](https://wsrv.nl) to reduce bandwidth.
Works in the reader, downloads, and covers/chapter thumbnails.

Settings are in **Settings → Advanced → Data Saver**.

| Setting | Default | Description |
|---------|---------|-------------|
| Data Saver Service | `NONE` | `NONE`, `BANDWIDTH_HERO`, or `WSRV_NL` |
| Bandwidth Hero Server | `""` | Proxy base URL, e.g. `http://localhost:8000` |
| Bandwidth Hero API Key | `""` | Optional key, Only use if proxy requires it |
| Use data saver in downloader | `true` | Compress downloaded chapter images |
| Use data saver for covers | `true` | Compress covers and chapter thumbnails |
| Ignore JPEG images | `false` | Skip `.jpg`/`.jpeg` URLs |
| Ignore GIF animations | `true` | Skip `.gif` URLs |
| Image quality | `40` | 1–100 (lower = smaller) |
| Convert to JPEG | `false` | Convert output to JPEG instead of preserving format |
| Convert to black and white | `false` | Bandwidth Hero only |
| Use AVIF format | `false` | Bandwidth Hero only |

---

## 2. Fork Build & Release

- Release workflow runs on this fork.
- FOSS split APKs (arm64-v8a, armeabi-v7a, x86, x86_64) are included in releases.
- Signing keystore can be passed as base64 (`storeFileBase64`) or a file path (`storeFile`).
- In-app updates come from `se7uh/mihon`.
