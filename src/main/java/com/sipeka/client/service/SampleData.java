package com.sipeka.client.service;

import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.LoginResult;
import com.sipeka.client.model.Pemain;
import com.sipeka.client.model.Role;
import com.sipeka.client.model.Tim;
import com.sipeka.client.model.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Data sampel (fallback) yang dipakai ketika server PHP REST API belum aktif,
 * sehingga tampilan tetap terisi dan siap di-screenshot.
 * Setiap method mengembalikan list baru (mutable) agar aman diubah oleh pemanggil.
 */
public final class SampleData {

    /** Akun demo offline. Hanya berlaku saat server API tidak dapat dihubungi. */
    private record DemoAccount(String username, String password, int userId) {
    }

    private static final List<DemoAccount> DEMO_ACCOUNTS = List.of(
            new DemoAccount("admin", "admin123", 1),
            new DemoAccount("bendahara", "bendahara123", 2),
            new DemoAccount("operator", "operator123", 3),
            new DemoAccount("peserta", "peserta123", 4)
    );

    private SampleData() {
        // Utility class
    }

    public static List<Role> roles() {
        return new ArrayList<>(List.of(
                new Role(1, "Administrator", true, "Panitia inti, akses penuh"),
                new Role(2, "Bendahara", true, "Validasi pembayaran & buku kas"),
                new Role(3, "Operator Pertandingan", false, "Input jadwal & skor pertandingan"),
                new Role(4, "Peserta", false, "Kapten tim, melihat jadwal & klasemen")
        ));
    }

    public static List<User> users() {
        return new ArrayList<>(List.of(
                user(1, 1, "Administrator", "admin", "Nana Irawan", "nana@polindra.ac.id", true, true),
                user(2, 2, "Bendahara", "bendahara", "Muhammad Azka Syamil J.", "azka@polindra.ac.id", true, true),
                user(3, 3, "Operator Pertandingan", "operator", "Alexander Raynanda W.", "alex@polindra.ac.id", true, false),
                user(4, 4, "Peserta", "peserta", "Rizky Pratama", "rizky@student.polindra.ac.id", true, false),
                user(5, 4, "Peserta", "kapten_phantom", "Fajar Nugraha", "fajar@student.polindra.ac.id", false, false)
        ));
    }

    public static List<CabangGame> cabangGames() {
        return new ArrayList<>(List.of(
                new CabangGame(1, "Mobile Legends: Bang Bang", "MLBB", 5, new BigDecimal("150000")),
                new CabangGame(2, "Valorant", "VAL", 5, new BigDecimal("200000")),
                new CabangGame(3, "eFootball", "EFB", 1, new BigDecimal("50000"))
        ));
    }

    public static List<Tim> tims() {
        return new ArrayList<>(List.of(
                new Tim(1, 1, "MLBB", "Polindra Wolves", "PWV", "Rizky Pratama", "081234567890", Tim.STATUS_LUNAS, true),
                new Tim(2, 1, "MLBB", "Indramayu Cyber", "IMC", "Dimas Saputra", "081298765432", Tim.STATUS_LUNAS, true),
                new Tim(3, 1, "MLBB", "TI Storm", "TIS", "Andi Wijaya", "085611112222", Tim.STATUS_BELUM_LUNAS, false),
                new Tim(4, 2, "VAL", "Phantom Five", "P5", "Fajar Nugraha", "085711223344", Tim.STATUS_BELUM_LUNAS, false),
                new Tim(5, 2, "VAL", "Vanguard ID", "VGD", "Reza Maulana", "087788990011", Tim.STATUS_LUNAS, true)
        ));
    }

    public static List<Pemain> pemains() {
        return new ArrayList<>(List.of(
                new Pemain(1, 1, "Polindra Wolves", "PWV.Kairi", "Rizky Pratama", "Jungler", Pemain.STATUS_INTI),
                new Pemain(2, 1, "Polindra Wolves", "PWV.Sanz", "Bagas Ramadhan", "Mid Laner", Pemain.STATUS_INTI),
                new Pemain(3, 1, "Polindra Wolves", "PWV.Lemon", "Yoga Prasetyo", "Roamer", Pemain.STATUS_INTI),
                new Pemain(4, 1, "Polindra Wolves", "PWV.Bravo", "Arif Hidayat", "Gold Laner", Pemain.STATUS_CADANGAN),
                new Pemain(5, 2, "Indramayu Cyber", "IMC.Xin", "Dimas Saputra", "EXP Laner", Pemain.STATUS_INTI),
                new Pemain(6, 4, "Phantom Five", "P5.TenZ", "Fajar Nugraha", "Duelist", Pemain.STATUS_INTI),
                new Pemain(7, 4, "Phantom Five", "P5.Boaster", "Gilang Mahendra", "Controller", Pemain.STATUS_CADANGAN)
        ));
    }

    /** Jadwal & hasil pertandingan contoh untuk Dashboard. */
    public static List<Object[]> recentMatches() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"ML-W1-01", "Polindra Esports League S1", "Regular Season W1", "Polindra Wolves", "2 - 1", "Indramayu Cyber", "SELESAI"});
        rows.add(new Object[]{"ML-W1-02", "Polindra Esports League S1", "Regular Season W1", "TI Storm", "1 - 1", "Delta Squad", "LIVE"});
        rows.add(new Object[]{"VAL-QF-01", "Polindra Valorant Cup 2026", "Quarter Final", "Phantom Five", "0 - 0", "Vanguard ID", "TERJADWAL"});
        return rows;
    }

    static Optional<LoginResult> authenticateDemo(String username, char[] password) {
        for (DemoAccount account : DEMO_ACCOUNTS) {
            if (account.username().equalsIgnoreCase(username)
                    && Arrays.equals(account.password().toCharArray(), password)) {
                return users().stream()
                        .filter(u -> u.getId() == account.userId())
                        .findFirst()
                        .map(u -> new LoginResult(u, null, Boolean.TRUE.equals(u.getAksesKas()), true));
            }
        }
        return Optional.empty();
    }

    private static User user(int id, int idRole, String namaRole, String username, String nama,
                             String email, boolean active, boolean aksesKas) {
        User user = new User();
        user.setId(id);
        user.setIdRole(idRole);
        user.setNamaRole(namaRole);
        user.setUsername(username);
        user.setNamaLengkap(nama);
        user.setEmail(email);
        user.setActive(active);
        user.setAksesKas(aksesKas);
        return user;
    }
}
