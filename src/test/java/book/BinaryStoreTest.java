package book;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BinaryStoreTest {
    @TempDir Path temp;

    @Test void readsNewDirectoryAsEmpty() throws IOException {
        assertTrue(new BinaryStore(temp.resolve("base.bin")).load().isEmpty());
    }

    @Test void restoresAllFieldsAfterReopening() throws IOException {
        Path path = temp.resolve("data/base.bin");
        var data = List.of(new Contact("Анна Сергеевна", List.of(
                new Phone("Домашний", "12345"), new Phone("Факс", "98765"))));
        new BinaryStore(path).save(data);
        assertEquals(data, new BinaryStore(path).load());
    }

    @Test void replacesPreviousVersionAndAllowsDeletingLastCard() throws IOException {
        var store = new BinaryStore(temp.resolve("base.bin"));
        var first = new Contact("А", List.of(new Phone("Факс", "123")));
        var edited = new Contact("Б", List.of(new Phone("Рабочий", "456")));
        store.save(List.of(first));
        store.save(List.of(edited));
        assertEquals(List.of(edited), store.load());
        store.save(List.of());
        assertTrue(store.load().isEmpty());
    }

    @Test void detectsTruncatedDatabaseAndPreservesIt() throws IOException {
        Path path = temp.resolve("base.bin");
        byte[] damaged = {0x50, 0x42, 0x4f, 0x4b};
        Files.write(path, damaged);
        assertThrows(IOException.class, () -> new BinaryStore(path).load());
        assertArrayEquals(damaged, Files.readAllBytes(path));
    }

    @Test void detectsUnexpectedTrailingBytes() throws IOException {
        Path path = temp.resolve("base.bin");
        var store = new BinaryStore(path);
        store.save(List.of());
        Files.write(path, new byte[]{1}, StandardOpenOption.APPEND);
        assertThrows(IOException.class, store::load);
    }
}
