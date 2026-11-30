package diagrammer.tools.com.cifreader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class CIFReaderConfig {

    private static final Properties props = new Properties();

    static {
        try (InputStream is = openConfig()) {
            props.load(is);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to load CIF Reader configuration", e);
        }
    }

    private static InputStream openConfig() throws IOException {

        String configPath = System.getenv("DT_CIF_CONFIG");

        if (configPath != null) {
            System.out.println("Loading external configuration: " + configPath);
            return Files.newInputStream(Path.of(configPath));
        }

        System.out.println("Loading classpath configuration.");
        
        Path path = Path.of(
        "/srv/data/workspace/DT.App/DT.CifReader/cif-reader.properties");
        
        InputStream is = Files.newInputStream(path);

        if (is == null) {
            throw new IOException("cif-reader.properties not found");
        }

        return is;
    }

    public static String get(String key) {
        String value = props.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required property not configured: " + key);
        }

        return value;
    }

    public static int getInt(String key) {
        return Integer.parseInt(props.getProperty(key));
    }

    public static String getRequiredEnv(String key) {
        String value = System.getenv(key);

        if (null != value && !value.isBlank()) {
            return value;
        }
        
        // Try again from the local env variables
        value = get(key);
        
        if (null != value && !value.isBlank()) {
            return value;
        }
        
        throw new IllegalStateException(
                    "Required environment variable not configured: " + key);
    }
}
