
package servlets;

import classes.JDBC;
import java.io.IOException;
import java.sql.ResultSet;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/AuthServlet")
public class AuthServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        // Mengambil input username dan password
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        JDBC db = new JDBC();

        try {
            if (db.isConnected) {

                // Mengamankan tanda petik pada input
                String safeUser = username != null
                        ? username.replace("'", "''") : "";

                String safePass = password != null
                        ? password.replace("'", "''") : "";

                // Memeriksa username dan password di database
                String sql = "SELECT nama_lengkap FROM users WHERE "
                        + "username = '" + safeUser
                        + "' AND password = '" + safePass + "'";

                ResultSet rs = db.getData(sql);

                if (rs != null && rs.next()) {

                    // Membuat session jika login berhasil
                    HttpSession session = request.getSession();

                    session.setAttribute("username", username);
                    session.setAttribute(
                            "namaLengkap",
                            rs.getString("nama_lengkap")
                    );

                    response.sendRedirect("dashboard.jsp");

                } else {

                    // Login gagal
                    response.sendRedirect("login.jsp?error=1");
                }

            } else {
                throw new ServletException(
                        "Koneksi database gagal: " + db.message
                );
            }

        } catch (Exception e) {

            throw new ServletException(e);

        } finally {

            // Menutup koneksi database
            db.disconnect();
        }
    }

    @Override
    protected void doGet(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        // Memeriksa permintaan logout
        if ("logout".equals(request.getParameter("action"))) {

            HttpSession session = request.getSession(false);

            if (session != null) {
                session.invalidate();
            }

            response.sendRedirect("login.jsp");

        } else {
            response.sendRedirect("login.jsp");
        }
    }
}
