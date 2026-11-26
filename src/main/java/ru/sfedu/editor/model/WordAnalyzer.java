package ru.sfedu.editor.model;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

public final class WordAnalyzer {
    private static final int BLOCK = 8192;
    private static final int LIMIT = 20;
    private static final Comparator<WordFrequency> ORDER = Comparator
            .comparingInt(WordFrequency::count).reversed().thenComparing(WordFrequency::word);

    private WordAnalyzer() {
    }

    static int countWords(CharSequence text) {
        int count = 0;
        boolean inside = false;
        for (int i = 0; i < text.length();) {
            int cp = Character.codePointAt(text, i);
            boolean letter = Character.isLetterOrDigit(cp);
            if (letter && !inside) {
                count++;
            }
            inside = letter;
            i += Character.charCount(cp);
        }
        return count;
    }

    public static AnalysisResult analyze(String text, String query, BooleanSupplier cancelled,
                                         IntConsumer progress) {
        Map<String, WordFrequency> counts = new HashMap<>();
        int start = -1;
        int nextCheckpoint = 0;
        for (int i = 0; i < text.length();) {
            if (i >= nextCheckpoint) {
                checkCancelled(cancelled);
                progress.accept((int) (80L * i / text.length()));
                nextCheckpoint = i + BLOCK;
            }
            int cp = text.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) {
                if (start < 0) {
                    start = i;
                }
            } else if (start >= 0) {
                addWord(counts, text, start, i);
                start = -1;
            }
            i += Character.charCount(cp);
        }
        if (start >= 0) {
            addWord(counts, text, start, text.length());
        }

        int matches = 0;
        for (int from = 0; !query.isEmpty() && from < text.length();) {
            checkCancelled(cancelled);
            int next = (int) Math.min((long) from + BLOCK, text.length());
            int end = (int) Math.min((long) next + query.length() - 1, text.length());
            int hit = text.indexOf(query, from, end);
            while (hit >= 0 && hit < next) {
                matches++;
                hit = text.indexOf(query, hit + 1, end);
            }
            from = next;
            progress.accept(80 + (int) (15L * from / text.length()));
        }

        var best = new PriorityQueue<>(LIMIT, ORDER.reversed());
        for (WordFrequency word : counts.values()) {
            checkCancelled(cancelled);
            if (best.size() < LIMIT) {
                best.add(word);
            } else if (ORDER.compare(word, best.element()) < 0) {
                best.remove();
                best.add(word);
            }
        }
        checkCancelled(cancelled);
        progress.accept(100);
        return new AnalysisResult(best.stream().sorted(ORDER).toList(), query, matches);
    }

    private static void addWord(Map<String, WordFrequency> counts, String text, int start, int end) {
        String word = text.substring(start, end).toLowerCase(Locale.ROOT);
        WordFrequency previous = counts.get(word);
        counts.put(word, previous == null
                ? new WordFrequency(word, 1, start, end)
                : new WordFrequency(previous.word(), previous.count() + 1,
                                    previous.firstStart(), previous.firstEnd()));
    }

    private static void checkCancelled(BooleanSupplier cancelled) {
        if (cancelled.getAsBoolean()) {
            throw new CancellationException();
        }
    }
}
