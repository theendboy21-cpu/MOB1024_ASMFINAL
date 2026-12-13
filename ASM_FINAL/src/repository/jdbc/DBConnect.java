package repository.jdbc;

import exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DBConnect {
    private static final Properties PROPS = new Properties();

    static {
        Path path = Path.of("db.properties");
        if (Files.exists(path)) {
            try (InputStream is = Files.newInputStream(path)) {
                PROPS.load(is);
            } catch (IOException e) {
                throw new DataAccessException("Không thể đọc file cấu hình db.properties", e);
            }
        }
    }

    private DBConnect() {}

    public static Connection getConnection() throws SQLException {
        String url = System.getProperty("db.url",
                PROPS.getProperty("db.url", "jdbc:sqlserver://localhost:1433;databaseName=warehouse_db;encrypt=true;trustServerCertificate=true"));
        String user = System.getProperty("db.user", PROPS.getProperty("db.user", "sa"));
        String password = System.getProperty("db.password", PROPS.getProperty("db.password", "123456"));
        return DriverManager.getConnection(url, user, password);
    }
    public static void main(String[] args) {
        try (Connection conn = getConnection()) {
            if (conn != null && !conn.isClosed()) {
                System.out.println("Kết nối thành công tới database: " + conn.getCatalog());
            }
        } catch (SQLException e) {
            System.out.println("Kết nối thất bại!");
            e.printStackTrace();
        }
    }
}