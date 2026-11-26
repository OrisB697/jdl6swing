package ru.sfedu.editor.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TextFileTest {
    @TempDir Path directory;

    @Test
    void roundTripsUtf8WithBomAndWindowsLineEndings() throws Exception {
        Path source = directory.resolve("пример.txt");
        String raw = "\uFEFFЛес\r\nморе\r\n";
        Files.writeString(source, raw);
        TextFile loaded = TextFile.read(source);
        assertEquals("Лес\nморе\n", loaded.text());
        loaded.write(source);
        assertEquals(raw, Files.readString(source));
    }

    @Test
    void rejectsMalformedUtf8() throws Exception {
        Path source = directory.resolve("битый.txt");
        Files.write(source, new byte[] {(byte) 0xff});
        assertThrows(java.io.IOException.class, () -> TextFile.read(source));
    }
}
