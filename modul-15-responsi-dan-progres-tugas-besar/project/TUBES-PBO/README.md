# Sakura Onsen Front Desk

Aplikasi web internal untuk membantu resepsionis mengelola kamar, tamu, reservasi, pembayaran, invoice, dan laporan operasional hotel. Proyek ini dibangun dengan Java 25, Spring Boot 3.5, Thymeleaf, Spring Security, dan penyimpanan data in-memory.

## Fitur

- Login resepsionis dan logout dengan sesi 30 menit.
- Dashboard kedatangan, keberangkatan, tamu menginap, kamar tersedia, dan okupansi.
- Papan status kamar serta timeline ketersediaan 14 hari.
- CRUD kamar dan tamu dengan validasi server-side.
- Wizard reservasi, pencarian ketersediaan, ubah jadwal, dan pembatalan.
- Check-in/check-out dengan pengecekan status dan sisa tagihan.
- Harga per malam berdasarkan tarif kamar, kenaikan Sabtu/Minggu, dan diskon reservasi.
- Pengaturan tarif dasar per tipe kamar dan persentase kenaikan akhir pekan pada papan kamar.
- Pembayaran Cash/QRIS simulasi dan invoice yang dapat dicetak.
- Laporan okupansi dan pendapatan harian/bulanan serta ekspor CSV.
- REST API, validasi data, CSRF, halaman error, pintasan keyboard, dan dukungan `prefers-reduced-motion`.

## Teknologi

| Komponen | Teknologi |
|---|---|
| Bahasa dan runtime | Java 25 |
| Framework | Spring Boot 3.5.16 |
| Tampilan | Thymeleaf, CSS, JavaScript |
| Keamanan | Spring Security |
| Build | Maven Wrapper |
| Pengujian | JUnit 5, Spring Test, MockMvc |
| Laporan cakupan | JaCoCo |
| Penyimpanan | Repository in-memory dengan data seed |

## Prasyarat

- JDK 25 atau lebih baru.
- Tidak memerlukan database eksternal.
- Tidak memerlukan instalasi Maven global karena Maven Wrapper sudah tersedia.

Untuk memeriksa versi Java:

```powershell
java -version
```

## Menjalankan aplikasi

### Windows

```powershell
.\mvnw.cmd spring-boot:run
```

### macOS / Linux

```shell
./mvnw spring-boot:run
```

Buka:

```text
http://localhost:8080
```

Data demo dibuat otomatis saat aplikasi pertama kali dijalankan. Seluruh perubahan data akan hilang ketika server dihentikan dan dijalankan ulang.

## Akun demo

| Username | Password | Resepsionis |
|---|---|---|
| `rina` | `sakura123` | Rina Takahashi |
| `kenji` | `onsen123` | Kenji Sato |

Akun tersebut hanya untuk demo lokal. Jangan gunakan kredensial ini di lingkungan produksi.

## Pengujian

### Windows

```powershell
.\mvnw.cmd test
```

### macOS / Linux

```shell
./mvnw test
```

Hasil pengujian tersedia di:

```text
target/surefire-reports/
target/site/jacoco/index.html
```

## Struktur proyek

```text
src/
├── main/
│   ├── java/com/sakuraonsen/
│   │   ├── model/        Entitas domain dan aturan status
│   │   ├── pricing/      Strategi perhitungan harga
│   │   ├── payment/      Strategi metode pembayaran
│   │   ├── report/       Generator laporan
│   │   ├── repository/   Kontrak dan penyimpanan in-memory
│   │   ├── service/      Logika bisnis aplikasi
│   │   ├── web/          Controller, DTO, dan error handling
│   │   └── config/       Security, konfigurasi, dan data seed
│   └── resources/
│       ├── templates/    Template Thymeleaf
│       ├── static/       CSS dan JavaScript
│       └── application.properties
└── test/java/com/sakuraonsen/
    ├── model/
    ├── pricing/
    ├── report/
    ├── service/
    └── web/
```

## Konfigurasi

Konfigurasi aplikasi terdapat di `src/main/resources/application.properties`:

```properties
server.port=8080
server.servlet.session.timeout=30m
sakura.hotel.check-in-time=14:00
sakura.hotel.check-out-time=12:00
sakura.pricing.base-standard=1500000
sakura.pricing.base-deluxe=2500000
sakura.pricing.base-suite=5000000
sakura.pricing.weekend-increase-percent=20
```

## Alur penggunaan utama

1. Masuk menggunakan salah satu akun demo.
2. Buka dashboard untuk melihat kedatangan, keberangkatan, dan okupansi hari ini.
3. Pilih **Reservasi Baru**, isi tanggal, jumlah tamu, kamar, dan data tamu.
4. Masukkan diskon reservasi (0–100%), tinjau rincian harga per malam, lalu konfirmasi reservasi.
5. Pada halaman detail reservasi, lakukan check-in, pembayaran, ubah data, atau pembatalan.
6. Setelah check-in, lakukan check-out dan pastikan tagihan lunas atau konfirmasi sisa tagihan.
7. Buka laporan untuk melihat okupansi dan pendapatan atau mengunduh CSV.

## Aturan bisnis utama

- Reservasi menggunakan satu kamar.
- Reservasi dengan status `CONFIRMED` atau `CHECKED_IN` tidak boleh overlap pada kamar yang sama.
- Reservasi yang berurutan pada hari yang sama diperbolehkan.
- Kamar berstatus `MAINTENANCE` tidak dapat dipesan.
- Satu malam dihitung ketika tanggal check-out lebih besar dari tanggal check-in.
- Harga dihitung untuk setiap malam: tarif dasar, kenaikan akhir pekan untuk Sabtu/Minggu, lalu diskon khusus reservasi. Total tersimpan sebagai snapshot agar perubahan tarif kamar tidak mengubah transaksi yang sudah dibuat.
- Tarif awal: Standard Rp1.500.000, Deluxe Rp2.500.000, Suite Rp5.000.000 per malam; kenaikan akhir pekan awal 20%. Pengaturan pada papan kamar menerapkan perubahan tarif dasar ke semua kamar dengan tipe tersebut.
- Quote frontend menggunakan API kalkulasi backend yang sama dengan proses penyimpanan reservasi. Penggunaannya tidak bergantung pada state harga lama di browser.
- Pembatalan hanya berlaku untuk status `CONFIRMED` dan memerlukan alasan.
- Check-out dengan sisa tagihan memerlukan pelunasan atau konfirmasi eksplisit.
- Pembayaran Cash menghitung kembalian; QRIS merupakan simulasi, bukan gateway nyata.
- Uang disimpan dan dihitung menggunakan `BigDecimal`.

## Penerapan OOP

| Konsep | Penerapan |
|---|---|
| Inheritance | `Receptionist` mewarisi `User`; `StandardRoom`, `DeluxeRoom`, dan `Suite` mewarisi `Room`. |
| Abstract class | `User` dan `Room` merupakan kelas abstrak. |
| Interface | `PricingStrategy`, `PaymentMethod`, `ReportGenerator`, dan `Repository<T>` menjadi kontrak implementasi. |
| Polymorphism | Strategi harga, metode pembayaran, dan generator laporan dipanggil melalui interface. |
| Encapsulation | Data domain bersifat private dan perubahan status serta validasi dilakukan melalui model atau service. |

Lokasi kode utama:

- [model](src/main/java/com/sakuraonsen/model/)
- [pricing](src/main/java/com/sakuraonsen/pricing/)
- [payment](src/main/java/com/sakuraonsen/payment/)
- [service](src/main/java/com/sakuraonsen/service/)
- [controller](src/main/java/com/sakuraonsen/web/controller/)

## Diagram kelas UML

```mermaid
classDiagram
    class User {
        <<abstract>>
        -Long userId
        -String username
        -String passwordHash
        -String fullName
    }
    class Receptionist {
        -String shiftName
    }
    class Room {
        <<abstract>>
        -Long roomId
        -String roomNumber
        -BigDecimal basePrice
        -int capacity
        -RoomStatus status
        +String getRoomType()
        +List~String~ getAmenities()
    }
    class StandardRoom
    class DeluxeRoom
    class Suite {
        -int jumlahRuang
        -boolean aksesLounge
    }
    class Customer {
        -Long customerId
        -String name
        -String identityNumber
        -String phone
        -String email
        -String notes
    }
    class Booking {
        -String bookingCode
        -LocalDate checkIn
        -LocalDate checkOut
        -int guests
        -BookingStatus status
        -LocalDateTime createdAt
        -String cancelReason
        +BigDecimal calculateTotal()
        +void cancel(String reason)
        +void checkIn(LocalDate date)
        +void checkOut()
    }
    class DateRange {
        -LocalDate start
        -LocalDate end
        +boolean overlaps(DateRange other)
        +int nights()
    }
    class PricingStrategy {
        <<interface>>
        +String getCode()
        +BigDecimal calculatePrice(Room room, DateRange range)
    }
    class RegularPricing
    class WeekendPricing
    class DiscountPricing
    class Payment {
        -Long paymentId
        -BigDecimal amount
        -BigDecimal tenderedAmount
        -BigDecimal changeAmount
        -LocalDateTime paidAt
        -String referenceCode
    }
    class PaymentMethod {
        <<interface>>
        +PaymentReceipt processPayment(BigDecimal amount, BigDecimal tendered)
    }
    class CashPayment
    class QrisPayment
    class Invoice {
        -String invoiceNumber
        -BigDecimal total
        -LocalDateTime issuedAt
    }
    class ReportGenerator {
        <<interface>>
        +String generate(ReportSummary summary)
    }
    class CsvReportGenerator
    class ConsoleReportGenerator

    User <|-- Receptionist
    Room <|-- StandardRoom
    Room <|-- DeluxeRoom
    Room <|-- Suite
    PricingStrategy <|.. RegularPricing
    PricingStrategy <|.. WeekendPricing
    PricingStrategy <|.. DiscountPricing
    PaymentMethod <|.. CashPayment
    PaymentMethod <|.. QrisPayment
    ReportGenerator <|.. CsvReportGenerator
    ReportGenerator <|.. ConsoleReportGenerator
    Customer "1" --> "0..*" Booking : memiliki
    Room "1" --> "0..*" Booking : dipesan
    Receptionist "1" --> "0..*" Booking : membuat
    Booking "1" --> "0..*" Payment : menerima
    Receptionist "1" --> "0..*" Payment : menerima pembayaran
    Booking "1" --> "0..1" Invoice : ditagihkan
    Booking "0..*" --> "1" PricingStrategy : dihitung dengan
    Booking ..> DateRange : membuat rentang masa inap
    Payment "0..*" --> "1" PaymentMethod : diproses dengan
```
