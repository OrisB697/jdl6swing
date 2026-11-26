package ru.sfedu.editor.model;

public final class EditorDocument {
    private final StringBuilder text;
    private int words;
    private boolean modified;

    public EditorDocument(String initialText) {
        text = new StringBuilder(initialText);
        words = WordAnalyzer.countWords(text);
    }

    public String text() {
        return text.toString();
    }

    public int length() {
        return text.length();
    }

    public int wordCount() {
        return words;
    }

    public boolean isModified() {
        return modified;
    }

    public void markSaved() {
        modified = false;
    }

    public void replace(int start, int end, String replacement) {
        int left = Math.max(0, start - 2);
        int right = Math.min(text.length(), end + 2);
        int oldCount = WordAnalyzer.countWords(text.substring(left, right));
        text.replace(start, end, replacement);
        int newRight = right - (end - start) + replacement.length();
        words += WordAnalyzer.countWords(text.substring(left, newRight)) - oldCount;
        modified = true;
    }
}
