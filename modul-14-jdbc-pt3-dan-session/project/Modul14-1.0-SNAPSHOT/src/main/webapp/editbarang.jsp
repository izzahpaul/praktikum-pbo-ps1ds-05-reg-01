<%@page import="classes.JDBC, java.sql.ResultSet"%>
<%
    String id = "";
    String nama = "";
    JDBC db = new JDBC();
    if (db.isConnected) {
        id = request.getParameter("id");
        ResultSet rs = db.getData(
        "select * from barang where id ='" + id + "'");
    if (rs.next()) {
            nama = rs.getString("nama");
        }
        db.disconnect();
    } else {
        out.print(db.message + "<br />");
    }
    %>
    <form method="post" action="BarangServlet?m=upd&id= <%=id%>">
        Nama Barang: <input type="text" name="nama" value="<%=nama%>"/> <br />
    <input type="submit" value="Edit" />
    </form>