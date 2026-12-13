# ECU Remap (Android, Kotlin)

Aplikasi Android sederhana untuk:
1. Membuka file **.bin** (dump data ECU)
2. Membuka file **.xdf** (definisi tabel: alamat, ukuran, rumus skala)
3. Menampilkan tabel sebagai **grid yang bisa diedit**
4. Menyimpan hasil edit ke file .bin baru
5. **Flash** (kirim) data ke ECU lewat kabel USB-serial

## Cara build
1. Buka folder ini di **Android Studio** (Hedgehog/Iguana ke atas).
2. Biarkan Gradle sync — akan otomatis mengunduh library `usb-serial-for-android` dari JitPack.
3. Jalankan ke HP Android (minimal Android 7.0 / API 24) yang port USB-nya mendukung USB Host (OTG).

## Struktur kode
| File | Fungsi |
|---|---|
| `XdfTable.kt` | Model satu definisi tabel (alamat, ukuran, rumus skala) |
| `XdfParser.kt` | Membaca file `.xdf` jadi daftar `XdfTable` |
| `BinFile.kt` | Baca/tulis nilai sel tabel dari/ke byte array `.bin` |
| `UsbSerialHelper.kt` | Buka koneksi USB-serial, kirim/terima byte |
| `FlashManager.kt` | Kirim data bin ke ECU per-blok lewat serial |
| `MainActivity.kt` | Layar pilih file + hubungkan USB |
| `TableEditorActivity.kt` | Layar grid tabel yang bisa diedit |

## ⚠️ Dua bagian yang WAJIB kamu sesuaikan sendiri

### 1. Format `.xdf`
`XdfParser.kt` menangani struktur XDF yang paling umum (`<XDFTABLE>`, `<EMBEDDEDDATA>`, `<MATH equation="...">`).
Jika file `.xdf` kamu punya tag/atribut berbeda, buka file itu dengan text editor, lihat strukturnya,
lalu sesuaikan fungsi `parse()` di `XdfParser.kt`.

### 2. Protokol komunikasi flasher (paling penting)
`FlashManager.kt` saat ini memakai **format paket contoh/placeholder**:
```
[0xAA][alamat 4 byte][panjang 2 byte][data][checksum 1 byte]
```
dan menganggap balasan `"OK"` sebagai tanda sukses.

Ini **hampir pasti berbeda** dari protokol asli alat flasher yang kamu pakai — setiap merek flasher
(KEIHIN, SHINDENGEN, atau board custom) punya perintah sendiri. Supaya flashing benar-benar berfungsi:

1. Cari dokumentasi/datasheet protokol komunikasi flasher kamu (perintah apa untuk read/write/erase, format baud rate, dsb).
2. Ganti isi fungsi `buildWriteCommand()` dan `isAck()` di `FlashManager.kt` sesuai spesifikasi itu.

Tanpa langkah ini, aplikasi akan tetap bisa: buka file, lihat & edit tabel, simpan .bin baru —
tapi bagian "Flash ke ECU" belum akan benar-benar menulis ke unit aslinya.

## Keamanan
Selalu simpan **cadangan file .bin asli** sebelum menulis ulang ke ECU. Kesalahan nilai tabel
(misalnya waktu pengapian atau AFR) bisa merusak mesin.
