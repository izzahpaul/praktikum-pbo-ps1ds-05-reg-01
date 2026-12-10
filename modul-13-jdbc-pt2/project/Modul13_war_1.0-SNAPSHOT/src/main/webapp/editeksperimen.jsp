<%@page import="classes.JDBC, java.sql.ResultSet"%>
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
    String idText = request.getParameter("id");

    int id = -1;
    boolean ditemukan = false;

    String nama = "";
    String algoritma = "";
    double akurasi = 0;

    try {
        id = Integer.parseInt(idText);

        JDBC db = new JDBC();

        if (db.isConnected) {
            ResultSet rs = db.getData(
                "SELECT * FROM eksperimen WHERE id = ?", id
            );

            if (rs != null && rs.next()) {
                ditemukan = true;
                nama = rs.getString("nama_model");
                algoritma = rs.getString("algoritma");
                akurasi = rs.getDouble("akurasi");
                rs.close();
            }

            db.disconnect();
        }

    } catch (Exception e) {
        ditemukan = false;
    }
%>

<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <title>Edit Eksperimen</title>
</head>
<body>

    <h2>Form Edit Eksperimen</h2>

    <% if (ditemukan) { %>

        <%
            String error = request.getParameter("error");

            if ("akurasi".equals(error)) {
        %>
            <p style="color:red;">
                Akurasi harus berupa angka antara 0 sampai 100.
            </p>
        <%
            } else if ("kosong".equals(error)) {
        %>
            <p style="color:red;">
                Semua kolom wajib diisi.
            </p>
        <%
            } else if ("db".equals(error)
                    || "simpan".equals(error)) {
        %>
            <p style="color:red;">
                Data gagal diperbarui.
            </p>
        <% } %>

        <form action="EksperimenServlet?m=upd&id=<%= id %>"
              method="POST">

            <p>
                Nama Model:
                <input type="text"
                       name="nama_model"
                       value="<%= escapeHTML(nama) %>"
                       maxlength="50"
                       required>
            </p>

            <p>
                Algoritma:
                <input type="text"
                       name="algoritma"
                       value="<%= escapeHTML(algoritma) %>"
                       maxlength="30"
                       required>
            </p>

            <p>
                Akurasi (%):
                <input type="number"
                       name="akurasi"
                       value="<%= akurasi %>"
                       min="0"
                       max="100"
                       step="any"
                       required>
            </p>

            <button type="submit">Update Data</button>

        </form>

    <% } else { %>

        <p style="color:red;">Data eksperimen tidak ditemukan.</p>

    <% } %>

    <br>

    <a href="daftareksperimen.jsp">
        Kembali ke Daftar Eksperimen
    </a>

</body>
</html>