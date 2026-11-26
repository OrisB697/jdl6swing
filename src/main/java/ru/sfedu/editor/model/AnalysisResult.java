package ru.sfedu.editor.model;

import java.util.List;

public record AnalysisResult(List<WordFrequency> words, String query, int matches) {
    public AnalysisResult {
        words = List.copyOf(words);
    }
}
