import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

public class GenerateSample {
    private static final String[] WORDS = {
            "озеро", "река", "лес", "сосна", "берег", "вода", "тропа", "осень",
            "ветер", "лист", "роща", "свет", "песок", "дождь", "поле", "трава",
            "мост", "земля", "птица", "ручей", "холм", "тень", "камень", "волна"
    };

    public static void main(String[] args) throws Exception {
        Path path = Path.of(args.length == 0 ? "examples/sample.txt" : args[0]);
        int megabytes = args.length < 2 ? 2 : Integer.parseInt(args[1]);
        if (megabytes <= 0) {
            throw new IllegalArgumentException("Размер в МиБ должен быть положительным");
        }
        Files.createDirectories(path.toAbsolutePath().getParent());
        var random = new Random(14);
        long bytes = 0;
        try (BufferedWriter out = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            while (bytes < megabytes * 1024L * 1024) {
                var line = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    if (i > 0) {
                        line.append(' ');
                    }
                    line.append(WORDS[random.nextInt(WORDS.length)]);
                }
                line.append('\n');
                String text = line.toString();
                out.write(text);
                bytes += text.getBytes(StandardCharsets.UTF_8).length;
            }
        }
    }
}
