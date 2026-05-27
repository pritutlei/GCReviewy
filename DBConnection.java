package gcreviewyadmin;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String HOST = "localhost";
    private static final String PORT = "3306";
    private static final String DB   = "gcreviewy";
    private static final String USER = "root";
    private static final String PASS = "";

    private static final String URL =
        "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB
        + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Manila";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USER, PASS);
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "MySQL Driver not found. Add mysql-connector-j.jar to Libraries.", e
            );
        }
    }
}