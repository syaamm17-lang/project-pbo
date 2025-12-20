import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class koneksi {
    public static void main(String[] args) {
        // 1. Detail Konfigurasi Database
        String url = "jdbc:mysql://localhost:3306/test_db";
        String user = "root";
        String password = "root";

        // 2. Mencoba Melakukan Koneksi
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            if (conn != null) {
                System.out.println("Koneksi Berhasil!");
            }
        } catch (SQLException e) {
            System.out.println("Koneksi Gagal: " + e.getMessage());
        }
    }
}