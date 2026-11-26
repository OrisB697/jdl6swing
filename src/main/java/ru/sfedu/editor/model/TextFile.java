package ru.sfedu.editor.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public record TextFile(String text, String newline, boolean bom) {
    public static TextFile read(Path path) throws IOException {
        String raw = Files.readString(path, StandardCharsets.UTF_8);
        boolean bom = raw.startsWith("\uFEFF");
        int cr = raw.indexOf('\r');
        String newline = "\n";
        if (cr >= 0) {
            newline = raw.startsWith("\r\n", cr) ? "\r\n" : "\r";
        }
        String text = raw.substring(bom ? 1 : 0).replace("\r\n", "\n").replace('\r', '\n');
        return new TextFile(text, newline, bom);
    }

    public void write(Path target) throws IOException {
        Path temp = Files.createTempFile(target.toAbsolutePath().getParent(), ".editor-", ".tmp");
        try {
            String output = (bom ? "\uFEFF" : "") + text.replace("\n", newline);
            Files.writeString(temp, output, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
