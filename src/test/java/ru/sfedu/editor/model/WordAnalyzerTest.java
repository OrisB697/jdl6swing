package ru.sfedu.editor.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.CancellationException;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class WordAnalyzerTest {
    @Test
    void countsCaseInsensitiveWordsAndOverlappingExactMatches() {
        var progress = new ArrayList<Integer>();
        var result = WordAnalyzer.analyze("Лес лес, лЕС! ааа", "аа", () -> false, progress::add);
        assertEquals(new WordFrequency("лес", 3, 0, 3), result.words().getFirst());
        assertEquals(2, result.matches());
        assertEquals(100, progress.getLast());
        assertEquals(progress.stream().sorted().toList(), progress);
    }

    @Test
    void keepsTwentyMostFrequentWithAlphabeticalTies() {
        String text = IntStream.range(0, 24).mapToObj(i -> "слово" + i)
                .collect(Collectors.joining(" ")) + " слово9";
        var result = WordAnalyzer.analyze(text, "", () -> false, p -> {});
        assertEquals(20, result.words().size());
        assertEquals("слово9", result.words().getFirst().word());
        var ties = result.words().stream().skip(1).map(WordFrequency::word).toList();
        assertEquals(ties.stream().sorted(Comparator.naturalOrder()).toList(), ties);
        assertEquals(0, result.matches());
    }

    @Test
    void countsAcrossBlockBoundariesAndRespectsCase() {
        String text = " ".repeat(8191) + "Аааа";
        var result = WordAnalyzer.analyze(text, "аа", () -> false, p -> {});
        assertEquals(2, result.matches());
        assertEquals(1, WordAnalyzer.analyze(text, "Аа", () -> false, p -> {}).matches());
    }

    @Test
    void emptyInputProducesAnEmptyResult() {
        var result = WordAnalyzer.analyze("", "лес", () -> false, p -> {});
        assertTrue(result.words().isEmpty());
        assertEquals(0, result.matches());
    }

    @Test
    void cancelsDuringScanning() {
        int[] progress = {0};
        assertThrows(CancellationException.class, () -> WordAnalyzer.analyze("слово ".repeat(5000),
                "о", () -> progress[0] > 0, percent -> progress[0] = percent));
    }
}
