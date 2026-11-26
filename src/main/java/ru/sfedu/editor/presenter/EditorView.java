package ru.sfedu.editor.presenter;

import ru.sfedu.editor.model.WordFrequency;

import java.util.List;

public interface EditorView {
    void replaceText(int start, int end, String text);
    void showDocument(String title, int words);
    void showFrequencies(List<WordFrequency> words, String summary);
    void showStatus(String message);
    void showError(String message);
    boolean confirm(String question);
}
