<%@page import="classes.JDBC, java.sql.ResultSet, java.util.Locale"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>

<%!
    private String escapeHTML(String value) {
        if (value == null) return "";

        return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#39;");
    }
%>

<%
    int total = 0;
    double rataRata = 0;
    double tertinggi = 0;

    // Mengambil statistik langsung dari SQL
    JDBC dbStat = new JDBC();

    if (dbStat.isConnected) {

        ResultSet statistik = dbStat.getData(
            "SELECT COUNT(*) AS total, "
            + "AVG(akurasi) AS rata_rata, "
            + "MAX(akurasi) AS tertinggi "
            + "FROM eksperimen"
        );

        if (statistik != null && statistik.next()) {
            total = statistik.getInt("total");
            rataRata = statistik.getDouble("rata_rata");
            tertinggi = statistik.getDouble("tertinggi");

            statistik.close();
        }

        dbStat.disconnect();
    }
%>

<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <title>Daftar Eksperimen</title>
</head>
<body>

    <h2>Daftar Eksperimen Model Machine Learning</h2>

    <p>
        <a href="tambaheksperimen.jsp">
            + Tambah Eksperimen
        </a>
    </p>

    <!-- Ringkasan Statistik -->
    <h3>Ringkasan Statistik</h3>

    <p>
        Jumlah Total Eksperimen:
        <b><%= total %></b>
    </p>

    <p>
        Rata-rata Akurasi:
        <b><%= String.format(Locale.US, "%.2f", rataRata) %>%</b>
    </p>

    <p>
        Akurasi Tertinggi:
        <b><%= String.format(Locale.US, "%.2f", tertinggi) %>%</b>
    </p>

    <!-- Tabel Data Eksperimen -->
    <h3>Data Eksperimen</h3>

    <table border="1" cellpadding="6" cellspacing="0">

        <tr>
            <th>ID</th>
            <th>Nama Model</th>
            <th>Algoritma</th>
            <th>Akurasi (%)</th>
            <th>Status</th>
            <th>Aksi</th>
        </tr>

        <%
            JDBC db = new JDBC();
            boolean adaData = false;

            if (db.isConnected) {

                ResultSet rs = db.getData(
                    "SELECT * FROM eksperimen ORDER BY id"
                );

                if (rs != null) {

                    while (rs.next()) {

                        adaData = true;

                        int id = rs.getInt("id");
                        String nama = rs.getString("nama_model");
                        String algoritma = rs.getString("algoritma");
                        double akurasi = rs.getDouble("akurasi");

                        String status = akurasi >= 80
                                ? "Baik"
                                : "Perlu Ditingkatkan";
        %>

        <tr>
            <td><%= id %></td>

            <td><%= escapeHTML(nama) %></td>

            <td><%= escapeHTML(algoritma) %></td>

            <td><%= akurasi %></td>

            <td><%= status %></td>

            <td>
                <a href="editeksperimen.jsp?id=<%= id %>">
                    Update
                </a>
            </td>
        </tr>

        <%
                    }

                    rs.close();
                }

                db.disconnect();

            } else {
        %>

        <tr>
            <td colspan="6">
                Koneksi database gagal.
            </td>
        </tr>

        <%
            }

            if (!adaData && db.isConnected == false) {
                // Status koneksi sudah ditampilkan di atas.
            } else if (!adaData) {
        %>

        <tr>
            <td colspan="6">Belum ada data eksperimen.</td>
        </tr>

        <%
            }
        %>

    </table>

</body>
</html>