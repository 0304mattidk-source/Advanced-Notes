package notes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class NoteConfig {
    static final int DEFAULT=16;

    static int load(Path file) throws IOException {
        if(Files.notExists(file)){
            Files.createDirectories(file.getParent());
            Files.writeString(file,"# Maximum pages per note (1-"+Page.MAX+"). Restart to apply.\nmaxPages="+DEFAULT+"\n");
        }
        Properties properties=new Properties();
        try(var reader=Files.newBufferedReader(file)){
            properties.load(reader);
        }
        int value=Integer.parseInt(properties.getProperty("maxPages","").trim());
        if(value<1 || value>Page.MAX)throw new IllegalArgumentException("Expected maxPages between 1 and "+Page.MAX);
        return value;
    }

    // Existing documents above the configured limit can shrink, but never grow.
    static int allowed(int configured,byte[] before) throws IOException {
        if(before.length==0)return configured;
        int previous=before[0]>=4 && before.length>=2?Byte.toUnsignedInt(before[1]):Page.COUNT;
        if(previous<1 || previous>Page.MAX)throw new IOException("Invalid page count");
        return Math.max(configured,previous);
    }
}
