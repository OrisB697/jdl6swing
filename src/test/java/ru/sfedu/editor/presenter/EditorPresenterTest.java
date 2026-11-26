package ru.sfedu.editor.presenter;

import org.junit.jupiter.api.Test;
import ru.sfedu.editor.model.TextFile;
import ru.sfedu.editor.model.WordAnalyzer;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EditorPresenterTest {
    private final FakeEditorView view = new FakeEditorView();
    private final EditorPresenter presenter = new EditorPresenter(view);

    private void analyze() {
        presenter.analyzed(presenter.revision(),
                WordAnalyzer.analyze(presenter.text(), "ре", () -> false, p -> {}));
    }

    @Test
    void insertsValidTextAndMarksDocumentDirty() {
        assertTrue(presenter.insert(0, 0, "море"));
        assertEquals("море", view.text.toString());
        assertEquals(1, view.words);
        assertTrue(view.title.endsWith("*"));
        assertFalse(presenter.mayDiscard());
    }

    @Test
    void rejectsBlankFragmentWithoutModifyingDocument() {
        assertFalse(presenter.insert(0, 0, "  "));
        assertTrue(view.error.contains("Введите"));
        assertEquals("", presenter.text());
        assertTrue(presenter.mayDiscard());
    }

    @Test
    void confirmsDeletionAndUsesSelectedWordFromFilteredRows() {
        presenter.insert(0, 0, "Лес море море");
        analyze();
        presenter.filter("ЛЕ");
        var selected = view.rows.getFirst();
        presenter.deleteOccurrence(selected);
        assertEquals("Лес море море", presenter.text());
        view.answer = true;
        presenter.deleteOccurrence(selected);
        assertEquals(" море море", view.text.toString());
        assertTrue(view.rows.isEmpty());
    }

    @Test
    void keepsFrequencyFilterWhenDocumentChanges() {
        presenter.filter(" РЕ ");
        presenter.insert(0, 0, "море лес");
        analyze();
        assertEquals("море", view.rows.getFirst().word());
        assertEquals(1, view.rows.size());
        presenter.insert(0, 0, "река ");
        analyze();
        assertEquals(2, view.rows.size());
        assertTrue(view.summary.endsWith("2"));
    }

    @Test
    void ignoresResultsFromAnOlderRevision() {
        presenter.insert(0, 0, "лес");
        long old = presenter.revision();
        var oldResult = WordAnalyzer.analyze("лес", "лес", () -> false, p -> {});
        view.answer = true;
        presenter.deleteRange(0, 3);
        assertFalse(presenter.analyzed(old, oldResult));
        assertTrue(view.rows.isEmpty());
    }

    @Test
    void newOpenAndSaveUpdateDocumentState() {
        presenter.open(Path.of("вход.txt"), new TextFile("абв", "\r\n", true));
        presenter.insert(3, 3, "\nстрока");
        assertEquals(new TextFile("абв\nстрока", "\r\n", true), presenter.fileToSave());
        presenter.saved(Path.of("итог.txt"));
        assertTrue(presenter.mayDiscard());
        assertEquals("итог.txt", view.title);
        presenter.newDocument();
        assertEquals("", view.text.toString());
        assertEquals(0, view.words);
    }
}
