import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class SetUpConnection {
    Properties props = new Properties();
    Connection conn;
    String url, user, password;
    CreateFile file;
    String errorMessage;
    public void createConfigFile() {
        file = new CreateFile();
        file.writeCredentials("db.url=jdbc:postgresql://localhost:5432/school_db",
                "db.user=ars",
                "db.password=ars0496");
    }

    public void getCredentials(File file) {
        try(FileInputStream fis = new FileInputStream(file)) {
            props.load(fis);
        } catch (IOException e) {
            System.out.println("Error while reading config file: " + e.getMessage());
        }
        this.url = props.getProperty("db.url");
        this.user = props.getProperty("db.user");
        this.password = props.getProperty("db.password");
    }

    public void createConnection() throws SQLException {
        try{
            conn = DriverManager.getConnection(this.url, this.user, this.password);
        } catch (SQLException e) {
            errorMessage = "Failed to create a connection";
            throw e;
        }
    }

    public void closeConnection() throws SQLException {
        try{
            if(conn != null && !conn.isClosed()) {
                conn.close();
                System.out.println("Connection is closed");
            }
        } catch (SQLException e) {
            errorMessage = "Failed to close a connection";
            throw e;
        }
    }
}
