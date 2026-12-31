import com.asyncapi.kmp.modelina.generators.ModelinaBlocking;
import com.asyncapi.kmp.modelina.generators.blood.*;
import com.asyncapi.kmp.modelina.metamodel.OutputModel;
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions;
import com.asyncapi.kmp.modelina.util.ModelLogger;
import com.asyncapi.kmp.parser.JavaAsyncApiParser;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Generates Blood models of every document of the oracle corpus, one namespace for each document.
 * Usage: java -cp asyncapi-cli.jar Corpus.java OUTPUT_DIR (see check.sh).
 */
public class Corpus {
    static final Path ORACLE = Path.of("testing/oracle");
    static final List<String> warnings = new ArrayList<>();
    static final Map<String, Integer> counts = new TreeMap<>();
    static int files;

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        List<Path> inputs = new ArrayList<>(find(ORACLE.resolve("inputs"), ".yml", ".yaml", ".json", ".avsc"));
        inputs.addAll(find(ORACLE.resolve("cases"), ".json"));
        for (Path input : inputs) {
            for (String variant : List.of("plain", "full")) run(input, variant, out);
        }
        warnings.stream().distinct().forEach(System.out::println);
        System.out.println(counts + ", " + files + " files");
    }

    static List<Path> find(Path root, String... extensions) throws Exception {
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(p -> Arrays.stream(extensions).anyMatch(e -> p.toString().endsWith(e))).sorted().toList();
        }
    }

    static void run(Path input, String variant, Path out) throws Exception {
        String name = ORACLE.relativize(input).toString().replace('\\', '/');
        Object document;
        try {
            document = load(input);
        } catch (Throwable e) {
            count(variant + " unreadable", name + ": " + e.getMessage());
            return;
        }
        if (document == null) return;
        String namespace = name.toLowerCase().replaceAll("\\.[a-z]+$", "").replaceAll("[^a-z0-9]+", "_") + "_" + variant;
        ModelLogger logger = new ModelLogger() {
            @Override public void warn(String message, Object... context) {
                if (message.startsWith("Blood")) warnings.add("warning " + name + ": " + message);
            }
        };
        BloodOptions.Builder options = BloodOptions.builder().logger(logger)
            .processorOptions(ProcessorOptions.builder().avro(true).build());
        if (variant.equals("full")) {
            options.addPreset(BloodPresets.bloodConstraintsPreset()).denyUnknownFields(true)
                .additionalProperties(BloodAdditionalProperties.ALL);
        }
        try {
            BloodCompleteModelOptions complete = BloodCompleteModelOptions.builder().namespace(namespace).build();
            List<OutputModel> models = ModelinaBlocking.generateToFilesResolvingRefsBlocking(
                new BloodGenerator(options.build()), document, out.resolve(namespace).toString(), complete, input.toUri().toString());
            files += models.size();
            count(variant + (models.isEmpty() ? " without models" : " generated"), models.isEmpty() ? name : null);
        } catch (Throwable e) {
            count(variant + " refused", name + ": " + e);
        }
    }

    static void count(String what, String detail) {
        counts.merge(what, 1, Integer::sum);
        if (detail != null) System.out.println(what + " " + detail);
    }

    /** The document that Modelina reads; null for a case that only points to an input file. */
    static Object load(Path file) throws Exception {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        String uri = file.toUri().toString();
        Object root = JavaAsyncApiParser.fromText(text, uri).parse().getDocument().getEffectiveRoot();
        if (file.startsWith(ORACLE.resolve("cases"))) {
            root = ((Map<?, ?>) root).get("input");
            if (!(root instanceof Map<?, ?> map) || !map.containsKey("asyncapi")) return root;
            text = json(root);
        } else if (!(root instanceof Map<?, ?> map) || !map.containsKey("asyncapi")) {
            return root;
        }
        return JavaAsyncApiParser.fromText(text, uri).parse().dereference().applyTraits().convertSchemaFormats().assignParserIds()
            .getDocument().getEffectiveRoot();
    }

    static String json(Object value) {
        if (value instanceof Map<?, ?> map) {
            StringJoiner fields = new StringJoiner(",", "{", "}");
            map.forEach((k, v) -> fields.add(json(k) + ":" + json(v)));
            return fields.toString();
        }
        if (value instanceof List<?> list) {
            StringJoiner items = new StringJoiner(",", "[", "]");
            list.forEach(item -> items.add(json(item)));
            return items.toString();
        }
        if (!(value instanceof String text)) return String.valueOf(value);
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < ' ') out.append(String.format("\\u%04x", (int) c));
            else out.append(c);
        }
        return out.append('"').toString();
    }
}
