package classes;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;


public class UNGUIDEDJDBC {

    private Connection con;
    private Statement stmt;
    private PreparedStatement ps;

    public boolean isConnected;
    public String message;

    public UNGUIDEDJDBC() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            String url = "jdbc:mysql://localhost:3306/test"
                    + "?useSSL=false&serverTimezone=Asia/Jakarta";

            // Sesuaikan password dengan konfigurasi MySQL lokal
            con = DriverManager.getConnection(
                    url, "root", "Izzah24"
            );

            isConnected = true;
            message = "Database connected";

        } catch (Exception e) {
            isConnected = false;
            message = e.getMessage();
        }
    }

    // Menjalankan INSERT, UPDATE, dan DELETE
    public int runQuery(String query, Object... params) {

    if (con == null) {
        message = "Koneksi database gagal";
        return -1;
    }

    try (PreparedStatement ps = con.prepareStatement(query)) {

        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }

        int result = ps.executeUpdate();

        message = result + " rows affected";

        return result;

    } catch (Exception e) {
        message = e.getMessage();
        return -1;
    }
}

    // Mengambil data tanpa parameter
    public ResultSet getData(String query) {
        try {
            stmt = con.createStatement();
            return stmt.executeQuery(query);

        } catch (Exception e) {
            message = e.getMessage();
            return null;
        }
    }

    // Mengambil data dengan parameter
    public ResultSet getData(String query, Object... params) {
        try {
            ps = con.prepareStatement(query);

            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }

            return ps.executeQuery();

        } catch (Exception e) {
            message = e.getMessage();
            return null;
        }
    }

    // Memutuskan koneksi database
    public void disconnect() {
        try {
            if (ps != null) {
                ps.close();
            }

            if (stmt != null) {
                stmt.close();
            }

            if (con != null) {
                con.close();
            }

            message = "Database disconnected";

        } catch (Exception e) {
            message = e.getMessage();
        }
    }
}