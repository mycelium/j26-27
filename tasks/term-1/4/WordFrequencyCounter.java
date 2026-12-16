import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WordFrequencyCounter {

    private static final int BLOCK_SIZE = 4096;

    public Map<String, Long> countWordsInMemory(Path filePath) throws IOException {
        String content = StandardCharsets.UTF_8.newDecoder()
                .decode(ByteBuffer.wrap(Files.readAllBytes(filePath)))
                .toString();
        return countWords(new StringReader(content));
    }

    public Map<String, Long> countWordsStreaming(Path filePath) throws IOException {
        try (Reader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            return countWords(reader);
        }
    }

    private Map<String, Long> countWords(Reader reader) throws IOException {
        Map<String, Long> frequencies = new HashMap<>();
        StringBuilder word = new StringBuilder();
        // Дополнительная ячейка нужна для старшего суррогата из предыдущего блока.
        char[] block = new char[BLOCK_SIZE + 1];
        int carried = 0;
        int charsRead;
        while ((charsRead = reader.read(block, carried, BLOCK_SIZE)) != -1) {
            int limit = carried + charsRead;
            boolean splitPair = Character.isHighSurrogate(block[limit - 1]);
            if (splitPair) {
                limit--;
            }

            for (int i = 0; i < limit; ) {
                int codePoint = Character.codePointAt(block, i, limit);
                if (Character.isLetter(codePoint)) {
                    word.appendCodePoint(codePoint);
                } else {
                    addWord(word, frequencies);
                }
                i += Character.charCount(codePoint);
            }

            carried = 0;
            if (splitPair) {
                block[0] = block[limit];
                carried = 1;
            }
        }

        addWord(word, frequencies);
        return frequencies;
    }

    private void addWord(StringBuilder word, Map<String, Long> frequencies) {
        if (word.length() > 0) {
            frequencies.merge(word.toString().toLowerCase(Locale.ROOT), 1L, Long::sum);
            word.setLength(0);
        }
    }

    public void printFrequencies(Map<String, Long> frequencies) {
        List<Map.Entry<String, Long>> entries = new ArrayList<>(frequencies.entrySet());
        entries.sort(Map.Entry.<String, Long>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey()));

        PrintWriter output = new PrintWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8));
        for (Map.Entry<String, Long> entry : entries) {
            output.println(entry.getKey() + ": " + entry.getValue());
        }
        output.flush();
    }

    public static void main(String[] args) {
        if (args.length != 2 || !(args[1].equals("memory") || args[1].equals("stream"))) {
            System.err.println("Использование: java WordFrequencyCounter <путь к файлу> <memory|stream>");
            System.exit(2);
            return;
        }

        WordFrequencyCounter counter = new WordFrequencyCounter();
        try {
            Path filePath = Paths.get(args[0]);
            Map<String, Long> frequencies = args[1].equals("memory")
                    ? counter.countWordsInMemory(filePath)
                    : counter.countWordsStreaming(filePath);
            counter.printFrequencies(frequencies);
        } catch (IOException | InvalidPathException e) {
            System.err.println("Не удалось прочитать файл «" + args[0] + "»: " + e.getMessage());
            System.exit(1);
        }
    }
}
