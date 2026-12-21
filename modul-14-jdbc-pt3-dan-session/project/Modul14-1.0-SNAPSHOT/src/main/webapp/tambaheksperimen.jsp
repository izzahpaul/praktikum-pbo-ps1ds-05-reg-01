<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <title>Tambah Eksperimen</title>
</head>
<body>

    <h2>Form Tambah Eksperimen</h2>

    <%
        String error = request.getParameter("error");

        if ("akurasi".equals(error)) {
    %>
        <p style="color:red;">
            Error: Akurasi harus berupa angka antara 0 sampai 100.
        </p>
    <%
        } else if ("kosong".equals(error)) {
    %>
        <p style="color:red;">
            Semua kolom wajib diisi.
        </p>
    <%
        } else if ("db".equals(error)) {
    %>
        <p style="color:red;">
            Koneksi database gagal.
        </p>
    <%
        } else if ("simpan".equals(error)) {
    %>
        <p style="color:red;">
            Data gagal disimpan.
        </p>
    <%
        }
    %>

    <form action="EksperimenServlet" method="POST">

        <p>
            Nama Model:
            <input type="text"
                   name="nama_model"
                   maxlength="50"
                   required>
        </p>

        <p>
            Algoritma:
            <input type="text"
                   name="algoritma"
                   maxlength="30"
                   required>
        </p>

        <p>
            Akurasi (%):
            <input type="number"
                   name="akurasi"
                   min="0"
                   max="100"
                   step="any"
                   required>
        </p>

        <button type="submit">Simpan</button>

    </form>

    <br>

    <a href="daftareksperimen.jsp">
        Kembali ke Daftar Eksperimen
    </a>

</body>
</html>