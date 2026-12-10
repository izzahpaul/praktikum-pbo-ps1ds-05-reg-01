package servlets;

import classes.UNGUIDEDJDBC;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "EksperimenServlet",
        urlPatterns = {"/EksperimenServlet"})

public class EksperimenServlet extends HttpServlet {

    protected void processRequest(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/html;charset=UTF-8");

        // Mengambil parameter dari form
        String menu = request.getParameter("m");

        String id = request.getParameter("id");
        String nama = request.getParameter("nama_model");
        String algoritma = request.getParameter("algoritma");
        String akurasiText = request.getParameter("akurasi");

        boolean update = "upd".equals(menu);

        String halamanForm = update
                ? "editeksperimen.jsp?id=" + id
                : "tambaheksperimen.jsp";

        // Validasi input kosong
        if (nama == null || nama.trim().isEmpty()
                || algoritma == null || algoritma.trim().isEmpty()
                || akurasiText == null || akurasiText.trim().isEmpty()) {

            response.sendRedirect(halamanForm + "&error=kosong");
            return;
        }

        // Validasi akurasi
        double akurasi;

        try {
            akurasi = Double.parseDouble(akurasiText);

            if (!Double.isFinite(akurasi)
                    || akurasi < 0 || akurasi > 100) {

                response.sendRedirect(
                        halamanForm + "&error=akurasi");
                return;
            }

        } catch (NumberFormatException e) {
            response.sendRedirect(
                    halamanForm + "&error=akurasi");
            return;
        }

        UNGUIDEDJDBC db = new UNGUIDEDJDBC();

        if (db.isConnected) {

            if ("upd".equals(menu)) {

                // UPDATE data eksperimen berdasarkan ID
                db.runQuery(
                        "UPDATE eksperimen SET nama_model = '"
                        + escapeSQL(nama) + "', algoritma = '"
                        + escapeSQL(algoritma) + "', akurasi = "
                        + akurasi + " WHERE id = " + Integer.parseInt(id)
                );

            } else {

                // INSERT data eksperimen baru
                db.runQuery(
                        "INSERT INTO eksperimen "
                        + "(nama_model, algoritma, akurasi) "
                        + "VALUES ('" + escapeSQL(nama) + "', '"
                        + escapeSQL(algoritma) + "', "
                        + akurasi + ")"
                );
            }

            db.disconnect();

        } else {
            response.sendRedirect(halamanForm + "&error=db");
            return;
        }

        // Kembali ke halaman daftar eksperimen
        response.sendRedirect("daftareksperimen.jsp");
    }

    // Mengamankan tanda petik pada input SQL
    private String escapeSQL(String text) {
        return text.replace("'", "''");
    }

    @Override
    protected void doGet(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        processRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        processRequest(request, response);
    }
}