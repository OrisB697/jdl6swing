package ru.sfedu.editor.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EditorDocumentTest {
    @Test
    void tracksWordsAfterInsertionReplacementAndRemoval() {
        EditorDocument doc = new EditorDocument("лесрека");
        doc.replace(3, 3, " ");
        assertEquals(2, doc.wordCount());
        doc.replace(4, 8, "и море");
        assertEquals(3, doc.wordCount());
        doc.replace(3, 6, "");
        assertEquals("лесморе", doc.text());
        assertEquals(1, doc.wordCount());
        assertTrue(doc.isModified());
        doc.markSaved();
        assertFalse(doc.isModified());
    }

    @Test
    void handlesEditsAtSurrogateBoundaries() {
        EditorDocument doc = new EditorDocument("а 𐐀 б");
        doc.replace(2, 3, "");
        assertEquals(2, doc.wordCount());
        doc.replace(2, 2, "\uD801");
        assertEquals(3, doc.wordCount());
        doc.replace(0, doc.text().length(), "");
        assertEquals(0, doc.wordCount());
    }
}
