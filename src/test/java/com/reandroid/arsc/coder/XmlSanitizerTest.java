package com.reandroid.arsc.coder;

import org.junit.Assert;
import org.junit.Test;

import java.util.Random;

public class XmlSanitizerTest {

    @Test
    public void testValidNameIsUnchanged() {
        String[] names = new String[]{"tint", "layout_width", "_a", "a-b.c1", "max_x", "_x12", "\u00e9t\u00e9"};
        for (String name : names) {
            Assert.assertEquals(name, XmlSanitizer.escapeName(name));
            Assert.assertEquals(name, XmlSanitizer.unEscapeName(name));
        }
    }
    @Test
    public void testInvalidName() {
        assertEscaped("_x003A_tint", ":tint");
        assertEscaped("_x0031_st", "1st");
        assertEscaped("a_x0020_b", "a b");
        assertEscaped("_x003C__x003E_", "<>");
    }
    @Test
    public void testNameThatLooksEscaped() {
        assertEscaped("_x005F_x003A_tint", "_x003A_tint");
        assertEscaped("_x005F_x003A_x003A_", "_x003A:");
    }
    @Test
    public void testRandomNames() {
        String chars = ":_x003AFf5- .a<\u00d7\ud83d\ude00";
        Random random = new Random(84);
        for (int i = 0; i < 100000; i++) {
            StringBuilder builder = new StringBuilder();
            int length = 1 + random.nextInt(16);
            for (int j = 0; j < length; j++) {
                builder.append(chars.charAt(random.nextInt(chars.length())));
            }
            String name = builder.toString();
            String escaped = XmlSanitizer.escapeName(name);
            Assert.assertTrue(escaped, escaped.matches("[A-Za-z_][A-Za-z0-9_.-]*"));
            Assert.assertEquals(name, XmlSanitizer.unEscapeName(escaped));
        }
    }

    private static void assertEscaped(String escaped, String name) {
        Assert.assertEquals(escaped, XmlSanitizer.escapeName(name));
        Assert.assertEquals(name, XmlSanitizer.unEscapeName(escaped));
    }
}
