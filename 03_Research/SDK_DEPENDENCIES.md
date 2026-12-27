# SDK Dependencies & Native Libraries (`SDK_DEPENDENCIES.md`)

## 1. Third-Party & Chipset SDKs

| Package | Purpose in Da Fit | Used for Normal `feea` BLE? | Confidence |
|---|---|---|---|
| `com.crrepa.ble` | Core CRREPA smartwatch SDK | **Yes** (primary) | **CONFIRMED** |
| `com.realsil.sdk.core.bluetooth` / `.dfu` | Realtek BLE DFU/OTA (`0000d0ff`, `00006287`) | **No** (7 imports in `com.crrepa`, none for normal `feea` transport) | **CONFIRMED** |
| `com.crrepa.ble.nrf.dfu` / `no.nordicsemi` | Nordic Semiconductor DFU (`32` files) | **No** (OTA only) | **CONFIRMED** |
| `com.sifli` / `com.crrepa.ble.sifli` | Sifli Serial Transport & DFU (`6473-5f696c666973`) | **No** (Sifli OTA/asset transport) | **CONFIRMED** |
| `com.jieli` | Jieli watch-face BMP/ASR helpers (`3` imports in `com.crrepa`) | **No** | **CONFIRMED** |
| `com.crrepa.ble.ota.goodix` / `H4.*` | Goodix firmware restore (`ff01`-`ff04`, `6e40ff02/03`) | **No** (recovery OTA only) | **CONFIRMED** |

## 2. Native Libraries (`split_config.arm64_v8a.apk` — 41 `.so` files)

- **Watch / BLE / Media-related `.so`:**
  - `libRtkAesJni.so` (Realtek OTA AES)
  - `libminilzo.so` (MiniLZO compression for watch-face/UI assets, paired with `com.crrepa.ble.lzo`)
  - `libezipmy.so` (EZIP watch-face/image compression)
  - `libjl_bmp_convert.so`, `libjl_opus.so`, `libjl_speex.so` (Jieli BMP/audio codecs)
  - `libnativelib.so` (native JNI helper)
- **Unrelated App/Ad/Map `.so`:** `libBaiduMapSDK_*`, `liblocSDK8b.so`, `libffmpegkit*.so`, `libav*.so`, `libcrashlytics*.so`, `libapminsight*.so`, `libpglarmor.so`, `libtt_ugen_layout.so`, etc.
- **Conclusion:** Normal `feea` command/response protocol is implemented in **Java**, not hidden in `.so` libraries (**CONFIRMED**).
