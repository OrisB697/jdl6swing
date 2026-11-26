package ru.sfedu.editor.presenter;

import ru.sfedu.editor.model.AnalysisResult;
import ru.sfedu.editor.model.EditorDocument;
import ru.sfedu.editor.model.TextFile;
import ru.sfedu.editor.model.WordFrequency;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class EditorPresenter {
    private final EditorView view;
    private EditorDocument document = new EditorDocument("");
    private Path path;
    private String newline = System.lineSeparator();
    private boolean bom;
    private long revision;
    private AnalysisResult result;
    private String filter = "";

    public EditorPresenter(EditorView view) {
        this.view = view;
    }

    public String text() {
        return document.text();
    }

    public long revision() {
        return revision;
    }

    public TextFile fileToSave() {
        return new TextFile(text(), newline, bom);
    }

    public boolean mayDiscard() {
        return !document.isModified() || view.confirm("В документе есть несохранённые изменения. Продолжить?");
    }

    public void open(Path filePath, TextFile file) {
        int oldLength = document.length();
        document = new EditorDocument(file.text());
        path = filePath;
        newline = file.newline();
        bom = file.bom();
        revision++;
        result = null;
        view.replaceText(0, oldLength, file.text());
        showDocument();
        showRows();
        view.showStatus(filePath == null ? "Новый документ" : "Файл открыт");
    }

    public void newDocument() {
        open(null, new TextFile("", System.lineSeparator(), false));
    }

    public void saved(Path filePath) {
        path = filePath;
        document.markSaved();
        showDocument();
        view.showStatus("Файл сохранён");
    }

    public void typed(int start, int end, String text) {
        document.replace(start, end, text);
        revision++;
        if (result != null) {
            result = null;
            showRows();
            view.showStatus("Текст изменён. Запустите анализ снова.");
        }
        showDocument();
    }

    public boolean insert(int start, int end, String fragment) {
        if (fragment.isBlank()) {
            view.showError("Введите текст фрагмента.");
            return false;
        }
        edit(start, end, fragment);
        return true;
    }

    public void deleteRange(int start, int end) {
        if (start == end) {
            view.showError("Выделите фрагмент текста для удаления.");
        } else if (view.confirm("Удалить выделенный фрагмент?")) {
            edit(start, end, "");
        }
    }

    public void deleteOccurrence(WordFrequency row) {
        if (row == null) {
            view.showError("Выберите слово в таблице.");
        } else if (result != null && result.words().contains(row)
                && view.confirm("Удалить первое вхождение слова «" + row.word() + "» из текста?")) {
            edit(row.firstStart(), row.firstEnd(), "");
        }
    }

    private void edit(int start, int end, String text) {
        typed(start, end, text);
        view.replaceText(start, end, text);
    }

    public void filter(String query) {
        filter = query.strip().toLowerCase(Locale.ROOT);
        showRows();
    }

    public boolean analyzed(long sourceRevision, AnalysisResult analysis) {
        if (sourceRevision != revision) {
            view.showStatus("Документ изменён во время анализа. Запустите анализ снова.");
            return false;
        }
        result = analysis;
        showRows();
        view.showStatus("Анализ завершён");
        return true;
    }

    private void showRows() {
        if (result == null) {
            view.showFrequencies(List.of(), "Запустите анализ документа");
            return;
        }
        var rows = result.words().stream().filter(w -> w.word().contains(filter)).toList();
        String summary = result.query().isEmpty() ? "Подстрока не задана"
                : "«" + result.query() + "» — вхождений: " + result.matches();
        view.showFrequencies(rows, summary);
    }

    private void showDocument() {
        String name = path == null ? "Без имени" : path.getFileName().toString();
        view.showDocument(name + (document.isModified() ? " *" : ""), document.wordCount());
    }
}
