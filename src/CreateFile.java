import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class CreateFile {
    File file;

    CreateFile() {
        this.file = new File("resources" + File.separator + "config.properties");
    }

    public void writeCredentials(String dbUrl, String dbUser, String dbPassword) {
        if(!file.exists() && file.getParentFile().mkdirs()) {
            System.out.println("File is created");
        }
        try(BufferedWriter bw = new BufferedWriter(new FileWriter(file))){
            bw.write(dbUrl);
            bw.newLine();
            bw.write(dbUser);
            bw.newLine();
            bw.write(dbPassword);
        } catch(IOException e) {
            System.out.println("Error while writing credentials: " + e.getMessage());
        }
    }
}
