package com.um.floodwatch.ui.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public final class ResendCountdownResourceTest {
    @Test
    public void countdownFormatsActualPluralResourceAtBoundaryValues() throws Exception {
        Map<String, String> templates = countdownTemplates();
        long[] values = {60L, 30L, 2L, 1L, 0L};
        String[] expected = {
            "Resend available in 60 seconds",
            "Resend available in 30 seconds",
            "Resend available in 2 seconds",
            "Resend available in 1 second",
            "Resend available in 0 seconds"
        };

        for (int i = 0; i < values.length; i++) {
            String quantity = values[i] == 1L ? "one" : "other";
            String rendered = String.format(Locale.US, templates.get(quantity), values[i]);
            assertEquals("Countdown for " + values[i] + " seconds", expected[i], rendered);
        }
    }

    private Map<String, String> countdownTemplates() throws Exception {
        File file = new File("src/main/res/values/plurals.xml");
        assertTrue("The Android plural resource file must be available to the test", file.isFile());
        Element resources = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getDocumentElement();
        NodeList plurals = resources.getElementsByTagName("plurals");
        for (int i = 0; i < plurals.getLength(); i++) {
            Element plural = (Element) plurals.item(i);
            if (!"account_resend_countdown".equals(plural.getAttribute("name"))) continue;
            Map<String, String> templates = new HashMap<>();
            NodeList items = plural.getElementsByTagName("item");
            for (int j = 0; j < items.getLength(); j++) {
                Element item = (Element) items.item(j);
                templates.put(item.getAttribute("quantity"), item.getTextContent());
            }
            assertNotNull("The one form must exist", templates.get("one"));
            assertNotNull("The other form must exist", templates.get("other"));
            return templates;
        }
        throw new AssertionError("account_resend_countdown plural resource was not found");
    }
}
