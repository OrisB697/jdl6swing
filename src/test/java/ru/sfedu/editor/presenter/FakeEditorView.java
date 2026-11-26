package ru.sfedu.editor.presenter;

import ru.sfedu.editor.model.WordFrequency;

import java.util.List;

final class FakeEditorView implements EditorView {
    final StringBuilder text = new StringBuilder();
    List<WordFrequency> rows = List.of();
    String title, summary, status, error;
    int words;
    boolean answer;

    @Override public void replaceText(int start, int end, String fragment) {
        text.replace(start, end, fragment);
    }
    @Override public void showDocument(String title, int words) {
        this.title = title;
        this.words = words;
    }
    @Override public void showFrequencies(List<WordFrequency> words, String summary) {
        rows = List.copyOf(words);
        this.summary = summary;
    }
    @Override public void showStatus(String message) { status = message; }
    @Override public void showError(String message) { error = message; }
    @Override public boolean confirm(String question) { return answer; }
}
