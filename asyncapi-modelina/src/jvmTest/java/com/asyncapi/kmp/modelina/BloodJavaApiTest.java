package com.asyncapi.kmp.modelina;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.asyncapi.kmp.modelina.constrain.ModelNameContext;
import com.asyncapi.kmp.modelina.generators.BloodBlocking;
import com.asyncapi.kmp.modelina.generators.ModelinaBlocking;
import com.asyncapi.kmp.modelina.generators.blood.*;
import com.asyncapi.kmp.modelina.metamodel.OutputModel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** The Blood API as Java sees it (D9, as {@link JavaApiTest}). */
public class BloodJavaApiTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final Map<String, Object> SCHEMA = Map.of(
        "$id", "Root",
        "type", "object",
        "properties", Map.of("address", Map.of("$ref", "#/definitions/Address")),
        "definitions", Map.of("Address", Map.of("type", "object", "properties", Map.of("postcode", Map.of("type", "string")))));

    @Test
    public void blood() throws IOException {
        BloodOptions options = BloodOptions.builder()
            .description(false)
            .additionalProperties(BloodAdditionalProperties.NONE)
            .addPreset(BloodPresets.bloodConstraintsPreset())
            .addPreset(BloodPreset.builder()
                .structPreset(BloodStructPreset.builder().field(args -> "// hook\n" + args.getContent()).build())
                .build())
            .build();
        BloodGenerator generator = new BloodGenerator(options);
        assertEquals("MyModel", BloodConstrainers.bloodModelNameConstraint().invoke(new ModelNameContext<>("my model", options)));
        assertEquals("my_model.blood", BloodGenerator.fileName("MyModel"));

        BloodCompleteModelOptions complete = new BloodCompleteModelOptions("shop");
        List<OutputModel> models = ModelinaBlocking.generateCompleteModelsResolvingRefsBlocking(generator, SCHEMA, complete);
        assertEquals(2, models.size());
        assertTrue(models.stream().allMatch(m -> m.getResult().startsWith("namespace shop\n") && m.getResult().contains("    // hook\n")));

        Path dir = tmp.newFolder("blood").toPath();
        assertEquals(3, BloodBlocking.generateToPackageResolvingRefsBlocking(generator, SCHEMA, dir.toString(), complete).size());
        assertTrue(Files.exists(dir.resolve("package.blood")));
    }
}
