# SI-PEKA Client Tier

Aplikasi klien SI-PEKA (Sistem Informasi Pengelolaan Esport & Kompetisi Akademik) berbasis Java Swing dengan FlatLaf UI.

## Teknologi
- Java 17 (bytecode), JDK 21 untuk build/runtime
- Maven 3.10.3 (build)
- FlatLaf, MigLayout, Gson, Java-WebSocket, OpenPDF

## Build
Project sudah mengonfigurasi **maven-shade-plugin** untuk menghasilkan executable Fat JAR (Uber JAR) yang menyeluruhkan semua dependency, dengan `Main-Class: com.sipeka.client.App` tercatat di `META-INF/MANIFEST.MF`.

## Cara Menjalankan Aplikasi

Pilih salah satu opsi di bawah:

### Opsi A: Jalankan langsung file .jar dari GitHub Releases (cepat, tanpa build)

Unduh file `.jar` terbaru dari halaman **Releases** repository ini, lalu jalankan:

```bash
java -jar si-peka-client-tier-1.0-SNAPSHOT.jar
```

Pastikan file yang diunduh adalah **fat/uber jar** (bukan yang berawalan `original-`).

### Opsi B: Build dari source code dengan Maven Wrapper (tanpa install Maven manual)

Clone repository ini, lalu build menggunakan Maven Wrapper yang sudah disertakan:

**Linux / macOS:**
```bash
./mvnw clean package -DskipTests
```

**Windows:**
```cmd
.\mvnw.cmd clean package -DskipTests
```

Setelah build selesai, jalankan file jar hasil build di folder `target/`:

```bash
java -jar target/si-peka-client-tier-1.0-SNAPSHOT.jar
```

## Akun Demo / Login

| Role | Username | Password |
| :--- | :--- | :--- |
| Admin | `nana_admin` | `admin123` |
| Operator | `alex_ops` | `operator123` |
| Bendahara | `azka_kas` | `bendahara123` |
| Peserta | `peserta_00015` | `pass15` |


## Catatan
- Jika muncul error `no main manifest attribute` atau `ClassNotFoundException`, pastikan menggunakan file `.jar` hasil shade (bukan `original-...`).
- Aplikasi membutuhkan koneksi jaringan ke server API SI-PEKA untuk fitur login dan data kompetisi.
