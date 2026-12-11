# Tegar CopyFlow — Desktop Java (Pencatatan Barang Toko & Kasir Fotokopi)

Konversi resmi dari project web JavaScript (Node.js/Express/HTML/CSS) ke aplikasi desktop murni **Java (Swing GUI)** dengan basis data **SQLite** dan sistem alokasi modal **FIFO (First-In, First-Out)** akurat.

---

## 📁 Struktur Direktori

```
TegarCopyFlow_Java/
├── bin/                       # Berkas bytecode (.class) hasil kompilasi
├── lib/
│   └── sqlite-jdbc.jar        # Driver resmi SQLite JDBC
├── src/
│   └── com/tegarcopyflow/
│       ├── Main.java          # Titik masuk utama aplikasi (GUI Launcher)
│       ├── model/             # Entitas data (Product, StockBatch, Sale, SaleItem, dll.)
│       ├── database/          # DatabaseManager (SQLite connection, DDL, Seeding)
│       ├── service/           # Logika bisnis & kalkulasi (Product, Stock, Sale, Expense, Report, Settings)
│       ├── ui/                # Antarmuka Grafis Swing (MainFrame, Dashboard, POS, Products, dll.)
│       └── test/              # AppTestSuite (Pengujian otomatis alur bisnis & FIFO)
├── build.bat                  # Script kompilasi via Windows CMD
├── run.bat                    # Script menjalankan aplikasi GUI
├── run-tests.bat              # Script menjalankan test suite otomatis
├── config.properties          # Konfigurasi path database SQLite
└── database.sqlite            # Basis data SQLite lokal
```

---

## ⚡ Fitur yang Berhasil Dikonversi

1. **Dashboard Ringkasan Real-Time**:
   - 5 Kartu Metrik Keuangan: Omzet Hari Ini, HPP (Modal Terjual FIFO), Laba Kotor, Pengeluaran Operasional, Laba Bersih.
   - Grafik Tren Penjualan & Laba 7 Hari (Java2D Bar Chart).
   - Kotak Peringatan Stok Barang (indikator HABIS dan MENIPIS sesuai `min_stock`).
   - Tabel Transaksi Penjualan Terakhir dengan tombol cetak struk cepat.

2. **Kasir & Point of Sale (POS)**:
   - Katalog produk interaktif dengan pencarian instan dan tab kategori (*Fotokopi, Print, Kertas, Buku, Finishing, Alat Tulis*).
   - Keranjang belanja real-time dengan pengatur kuantitas (+ / - / hapus) dan kalkulasi subtotal otomatis.
   - Pilihan metode pembayaran (*Tunai/Cash, QRIS, Transfer*).
   - Tombol Uang Cepat (*Uang Pas, 10.000, 20.000, 50.000, 100.000*) dan kalkulasi uang kembalian instan.
   - Kolom catatan pemesan/transaksi.

3. **Struk Transaksi Thermal & Pencetakan**:
   - Pratinjau struk kasir format thermal (58mm/80mm) autentik lengkap dengan identitas toko, nomor invoice unik (`TRX-YYYYMMDD-####`), rincian item, total tagihan, tunai, kembalian, dan ucapan terima kasih.
   - Fitur cetak langsung ke printer thermal fisik via `java.awt.print.PrinterJob`.

4. **Katalog Master Barang & Jasa**:
   - Pembedaan jenis item antara **Barang Fisik** (dengan pelacakan batch stok FIFO) dan **Jasa** (seperti fotokopi/print dengan biaya pokok per unit).
   - Tambah produk baru dengan opsi stok awal dan harga modal awal.
   - Edit produk, pembaruan harga jual konsumen dengan pencatatan otomatis ke `selling_price_history`.
   - Toggle status aktif / nonaktif.
   - Hapus produk aman (dengan validasi mencegah penghapusan jika barang sudah pernah dipakai transaksi atau masih memiliki stok fisik).
   - Dialog Detail Produk: Sisa stok, harga jual, total nilai persediaan, daftar batch FIFO aktif, serta mutasi pergerakan stok.

5. **Manajemen Stok & Alokasi FIFO**:
   - Form Restock Barang Masuk: Membuat batch stok baru secara mandiri tanpa mencampur harga modal yang berbeda (*Strict FIFO Batching*).
   - Form Penyesuaian Stok (*Adjustment*):
     - `DAMAGE` (Barang Rusak) & `LOSS` (Barang Hilang): Mengurangi sisa unit dari batch tertua secara otomatis.
     - `FOUND` (Barang Ditemukan): Menambahkan batch baru dengan modal per unit.
     - `CORRECTION` (Koreksi): Penyesuaian ke atas maupun ke bawah.
   - Pelacak Batch Stok Aktif (*FIFO Tracker Table*): Menampilkan sisa unit dan nilai aset sisa pada masing-masing batch.

6. **Pengeluaran Operasional Toko**:
   - Pencatatan biaya rutin (*Listrik & Air, Tinta/Operasional, Gaji, Sewa, Perlengkapan, Lainnya*).
   - Filter riwayat pengeluaran berdasarkan rentang tanggal.
   - Total akumulasi pengeluaran.

7. **Laporan Keuangan & Analisis Laba**:
   - Filter periode: **Hari Ini**, **Minggu Ini**, **Bulan Ini**, **Tahun Ini**, dan **Rentang Khusus (Custom Date)**.
   - Perhitungan Laba Rugi lengkap: Omzet, HPP FIFO, Laba Kotor, Margin Kotor (%), Pengeluaran Operasional, Laba Bersih Akhir, Margin Bersih (%).
   - Tabel Performa Penjualan Per Produk & Jasa (*Best Sellers & Kontribusi Laba*).
   - Log seluruh invoice transaksi penjualan lengkap dengan rincian status.
   - Pembatalan transaksi penjualan (*Cancel Sale*): Mengembalikan sisa stok fisik ke batch asalnya secara presisi.
   - **Ekspor Dokumen Laporan Resmi (PDF)**: Dokumen A4 berstandar eksekutif lengkap dengan kartu KPI keuangan, tabel penjualan produk/jasa, rincian biaya operasional, log transaksi, penomoran halaman otomatis, dan kolom tanda tangan pengesahan kasir/pemilik toko.
   - **Ekspor Dokumen Spreadsheet Excel (.xls)**: Lembar kerja Microsoft Excel berformat rapi dan profesional lengkap dengan warna korporat, cell number format (Rupiah, persentase, proteksi nomor invoice), 8 kartu KPI, tabel laba rugi komprehensif, performa produk, dan rincian pengeluaran operasional.

8. **Pengaturan & Identitas Toko**:
   - Pengubahan Profil Toko (*Nama Toko, Slogan, Alamat, No. WhatsApp/Telp, Catatan Footer Struk*).
   - Informasi status database dan integritas sistem.

---

## 🚀 Cara Menjalankan Aplikasi Melalui Windows CMD

Pastikan Java JDK/JRE (versi 17 ke atas, teruji sempurna pada Java 25) telah terpasang di sistem.

### 1. Buka Windows Command Prompt (CMD)
Arahkan direktori aktif ke folder hasil konversi:
```cmd
cd /d "d:\Mini Project\TegarCopyFlow_Java"
```

### 2. Kompilasi Source Code
Jalankan perintah:
```cmd
build.bat
```
Atau manual:
```cmd
javac -encoding UTF-8 -cp "lib\sqlite-jdbc.jar" -d bin src\com\tegarcopyflow\model\*.java src\com\tegarcopyflow\database\*.java src\com\tegarcopyflow\service\*.java src\com\tegarcopyflow\ui\*.java src\com\tegarcopyflow\test\*.java src\com\tegarcopyflow\Main.java
```

### 3. Jalankan Aplikasi GUI Desktop
Cukup jalankan:
```cmd
run.bat
```
Atau manual:
```cmd
java -cp "bin;lib\sqlite-jdbc.jar" com.tegarcopyflow.Main
```

### 4. Menjalankan Pengujian Otomatis (Test Suite)
Untuk memvalidasi integritas logika bisnis, perhitungan HPP FIFO, dan transaksi:
```cmd
run-tests.bat
```
Atau manual:
```cmd
java -cp "bin;lib\sqlite-jdbc.jar" com.tegarcopyflow.test.AppTestSuite
```
Semua 10 skenario pengujian bisnis lolos 100% tanpa kesalahan!
