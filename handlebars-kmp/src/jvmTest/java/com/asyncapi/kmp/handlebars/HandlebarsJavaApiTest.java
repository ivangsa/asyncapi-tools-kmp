package com.asyncapi.kmp.handlebars;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.Assert;
import org.junit.Test;

/** Java callers use the same environment, helpers, and templates (D9). */
public class HandlebarsJavaApiTest {
    @Test
    public void compilesFromJava() {
        Handlebars hb = Handlebars.create();
        hb.registerHelper("shout", (context, options) -> options.getParams().get(0) + "!");
        Template template = hb.compile("{{shout name}}");
        Map<String, Object> ctx = new LinkedHashMap<String, Object>();
        ctx.put("name", "Ada");
        Assert.assertEquals("Ada!", template.apply(ctx));
    }

    @Test
    public void registersAPartialAndAFrame() {
        Handlebars hb = Handlebars.create();
        hb.registerPartial("who", "{{name}}");
        DataFrame frame = Handlebars.createFrame(null);
        frame.set("role", "dev");
        Template template = hb.compile("{{> who}} {{@role}}");
        Map<String, Object> ctx = new LinkedHashMap<String, Object>();
        ctx.put("name", "Ada");
        Assert.assertEquals("Ada dev", template.apply(ctx, new RuntimeOptions(frame)));
    }
}
