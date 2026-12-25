package com.reandroid.archive;

import com.reandroid.apk.ApkModule;
import com.reandroid.apk.ApkModuleTest;
import com.reandroid.arsc.chunk.TableBlock;
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock;
import com.reandroid.archive.writer.ApkByteWriter;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.zip.Deflater;

public class ApkWriterTest {
    @Test
    public void testArchiveByteReadAndWriter() throws IOException {
        ApkModule apkModule_1 = getApkModule();
        Assert.assertNotNull("Null source ApkModule", apkModule_1);
        byte[] bytes = apkModule_1.writeApkBytes();
        ApkModule apkModule2 = ApkModule.readApkBytes(bytes);
        Assert.assertNotNull("Null ApkModule loaded from byte array", apkModule_1);
        AndroidManifestBlock manifestBlock = apkModule2.getAndroidManifest();
        Assert.assertNotNull("Null manifest block", manifestBlock);
        TableBlock tableBlock = apkModule2.getTableBlock();
        Assert.assertNotNull("Null table block", tableBlock);
        InputSource inputSource = apkModule2.getInputSource("classes.dex");
        Assert.assertNotNull("Null classes.dex input source", inputSource);
    }
    @Test
    public void testArchiveStreamWriter() throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        getApkModule().writeApk(outputStream);
        outputStream.close();

        ApkModule apkModule2 = ApkModule.readApkBytes(outputStream.toByteArray());

        AndroidManifestBlock manifestBlock = apkModule2.getAndroidManifest();
        Assert.assertNotNull("Missing manifest", manifestBlock);
        TableBlock tableBlock = apkModule2.getTableBlock();
        Assert.assertNotNull("Missing table",tableBlock);
        InputSource inputSource = apkModule2.getInputSource("classes.dex");
        Assert.assertNotNull("Missing classes.dex", inputSource);
    }

    @Test
    public void testCompressionLevel() throws IOException {
        byte[] content = createCompressibleBytes();
        int none = writeWithLevel(content, Deflater.NO_COMPRESSION);
        int fastest = writeWithLevel(content, Deflater.BEST_SPEED);
        int best = writeWithLevel(content, Deflater.BEST_COMPRESSION);

        Assert.assertTrue(none > content.length);
        Assert.assertTrue(fastest < none);
        Assert.assertTrue(best < fastest);
        Assert.assertEquals(writeWithLevel(content, 6),
                writeWithLevel(content, Deflater.DEFAULT_COMPRESSION));
    }
    @Test(expected = IllegalArgumentException.class)
    public void testCompressionLevelTooHigh() {
        new ApkByteWriter(new InputSource[0]).setCompressionLevel(10);
    }
    @Test(expected = IllegalArgumentException.class)
    public void testCompressionLevelTooLow() {
        new ApkByteWriter(new InputSource[0]).setCompressionLevel(-2);
    }

    private static int writeWithLevel(byte[] content, int level) throws IOException {
        ApkByteWriter writer = new ApkByteWriter(new InputSource[]{
                new ByteInputSource(content, "assets/content.txt")});
        writer.setCompressionLevel(level);
        writer.write();
        byte[] bytes = writer.toByteArray();

        InputSource inputSource = ApkModule.readApkBytes(bytes)
                .getInputSource("assets/content.txt");
        Assert.assertEquals(Archive.DEFLATED, inputSource.getMethod());
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        inputSource.write(outputStream);
        Assert.assertArrayEquals(content, outputStream.toByteArray());
        return bytes.length;
    }
    private static byte[] createCompressibleBytes() {
        Random random = new Random(0);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 20000; i++) {
            builder.append("word").append(random.nextInt(500)).append(' ');
        }
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    private ApkModule getApkModule() throws IOException {
        ApkModuleTest apkModuleTest = new ApkModuleTest();
        return apkModuleTest.createApkModule();
    }
}
