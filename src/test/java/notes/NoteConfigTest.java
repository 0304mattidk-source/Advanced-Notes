package notes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class NoteConfigTest {
    @Test void createsAndReadsConfig(@TempDir Path dir) throws IOException {
        var file=dir.resolve("config/advancednotes.properties");
        assertEquals(16,NoteConfig.load(file));
        assertTrue(Files.readString(file).contains("maxPages=16"));
        for(int limit:new int[]{1,3,16,32}){
            Files.writeString(file,"maxPages="+limit);
            assertEquals(limit,NoteConfig.load(file));
        }
        for(String invalid:new String[]{"0","33","abc",""}){
            Files.writeString(file,"maxPages="+invalid);
            assertThrows(IllegalArgumentException.class,()->NoteConfig.load(file));
        }
    }

    @Test void lowerLimitPreservesExistingPages() throws IOException {
        var old=Page.decode(new byte[0],true);
        assertEquals(2,NoteConfig.allowed(2,new byte[0]));
        assertEquals(4,NoteConfig.allowed(2,Page.encode(old)));
        assertEquals(3,NoteConfig.allowed(2,Page.encode(Page.remove(old,0))));
        assertEquals(4,NoteConfig.allowed(2,new byte[]{3}));
        assertEquals(32,NoteConfig.allowed(32,Page.encode(old)));
    }
}
