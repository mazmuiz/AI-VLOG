# AI ZIP Agent

## Konfigurasi
- Lokal: salin `local.properties.example` jadi `local.properties`, isi `API_KEY` dan `BASE_URL`.
- GitHub Actions: tambahkan secrets `API_KEY` dan `BASE_URL` di Settings > Secrets and variables > Actions.

## Build
Lokal: buka di Android Studio, atau `gradle assembleDebug`.
CI: push ke `main`, APK ada di Artifacts.
