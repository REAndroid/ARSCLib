package com.reandroid.arsc.chunk.xml;

import com.reandroid.arsc.value.DataType;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.xmlpull.v1.XmlPullParser;

public class ResXmlPullParserTest {

    private static final String URI = "http://schemas.android.com/apk/res/android";

    private ResXmlPullParser parser;

    @Before
    public void createParser() throws Exception {
        ResXmlDocument document = new ResXmlDocument();
        ResXmlElement element = document.getDocumentElement();
        element.setName("LinearLayout");
        element.getOrCreateAndroidAttribute("id", 0x010100d0)
                .setTypeAndData(DataType.REFERENCE, 0x7f010002);
        element.getOrCreateAndroidAttribute("orientation", 0x010100c4)
                .setTypeAndData(DataType.DEC, 1);
        element.getOrCreateAndroidAttribute("gravity", 0x010100af)
                .setTypeAndData(DataType.HEX, 0x11);
        element.getOrCreateAndroidAttribute("enabled", 0x0101000e)
                .setTypeAndData(DataType.BOOLEAN, 0);
        element.getOrCreateAndroidAttribute("text", 0x0101014f)
                .setDataAsString("hello");
        element.getOrCreateAttribute("class", 0)
                .setDataAsString("com.example.View");
        element.getOrCreateAttribute("style", 0)
                .setTypeAndData(DataType.REFERENCE, 0x7f020003);
        document.refreshFull();

        parser = new ResXmlPullParser(document);
        while (parser.next() != XmlPullParser.START_TAG) {
            Assert.assertNotEquals(XmlPullParser.END_DOCUMENT, parser.getEventType());
        }
    }

    @Test
    public void testIntegerAttribute() {
        Assert.assertEquals(1, parser.getAttributeIntValue(URI, "orientation", 5));
        Assert.assertEquals(1, parser.getAttributeUnsignedIntValue(URI, "orientation", 5));
        Assert.assertEquals(0x11, parser.getAttributeIntValue(URI, "gravity", 5));
        Assert.assertTrue(parser.getAttributeBooleanValue(URI, "orientation", false));
        Assert.assertFalse(parser.getAttributeBooleanValue(URI, "enabled", true));
    }
    @Test
    public void testIntegerAttributeByIndex() {
        int index = indexOf(0x010100c4);
        Assert.assertEquals(1, parser.getAttributeIntValue(index, 5));
        Assert.assertEquals(1, parser.getAttributeUnsignedIntValue(index, 5));
        Assert.assertTrue(parser.getAttributeBooleanValue(index, false));
    }
    @Test
    public void testDefaultForMissingAttribute() {
        Assert.assertEquals(5, parser.getAttributeIntValue(URI, "missing", 5));
        Assert.assertEquals(5, parser.getAttributeUnsignedIntValue(URI, "missing", 5));
        Assert.assertEquals(5, parser.getAttributeResourceValue(URI, "missing", 5));
        Assert.assertTrue(parser.getAttributeBooleanValue(URI, "missing", true));
    }
    @Test
    public void testDefaultForOtherType() {
        Assert.assertEquals(5, parser.getAttributeIntValue(URI, "text", 5));
        Assert.assertTrue(parser.getAttributeBooleanValue(URI, "text", true));
        Assert.assertTrue(parser.getAttributeBooleanValue(indexOf(0x0101014f), true));
        Assert.assertEquals(5, parser.getAttributeResourceValue(URI, "text", 5));
    }
    @Test
    public void testIdAttributeResourceValue() {
        Assert.assertEquals(0x7f010002, parser.getAttributeResourceValue(URI, "id", 5));
        Assert.assertEquals(0x7f010002, parser.getIdAttributeResourceValue(5));
    }

    @Test
    public void testClassAndStyleAttribute() {
        // "id" is a reference, it has no string value
        Assert.assertNull(parser.getIdAttribute());
        Assert.assertEquals("com.example.View", parser.getClassAttribute());
        Assert.assertEquals(0x7f020003, parser.getStyleAttribute());
    }
    @Test
    public void testListValue() {
        String[] options = new String[]{"other", "hello"};
        Assert.assertEquals(1, parser.getAttributeListValue(URI, "text", options, 5));
        Assert.assertEquals(5, parser.getAttributeListValue(URI, "text", new String[]{"other"}, 5));
        Assert.assertEquals(0x11, parser.getAttributeListValue(URI, "gravity", options, 5));
        Assert.assertEquals(5, parser.getAttributeListValue(URI, "missing", options, 5));
    }

    private int indexOf(int nameId) {
        int count = parser.getAttributeCount();
        for (int i = 0; i < count; i++) {
            if (parser.getAttributeNameResource(i) == nameId) {
                return i;
            }
        }
        throw new AssertionError("Missing attribute: " + nameId);
    }
}
