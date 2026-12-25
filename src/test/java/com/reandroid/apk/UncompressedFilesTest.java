package com.reandroid.apk;

import com.reandroid.TestUtils;
import com.reandroid.archive.Archive;
import com.reandroid.archive.ByteInputSource;
import com.reandroid.archive.InputSource;
import com.reandroid.utils.io.FileUtil;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

public class UncompressedFilesTest {

    private static final String STORED = "assets/stored.bin";
    private static final String DEFLATED = "assets/deflated.bin";

    @Test
    public void testAddKeepsMethod() throws IOException {
        ApkModule apkModule = createApkModule();
        assertMethods(ApkModule.readApkBytes(apkModule.writeApkBytes()));

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        apkModule.writeApk(outputStream);
        assertMethods(ApkModule.readApkBytes(outputStream.toByteArray()));

        File file = new File(TestUtils.getTempDir(), "uncompressed_files.apk");
        apkModule.writeApk(file);
        ApkModule written = ApkModule.loadApkFile(file);
        assertMethods(written);
        written.close();
        Assert.assertTrue(file.delete());
    }
    @Test
    public void testRemovePathCompresses() throws IOException {
        ApkModule apkModule = createApkModule();
        apkModule.getUncompressedFiles().removePath(STORED);

        apkModule = ApkModule.readApkBytes(apkModule.writeApkBytes());
        assertMethod(Archive.DEFLATED, apkModule, STORED);
    }
    @Test
    public void testEncodersFollowUncompressedFilesJson() throws IOException {
        File dir = new File(TestUtils.getTempDir(), "uncompressed_files");
        FileUtil.deleteDirectory(dir);

        ApkModule apkModule = new ApkModuleTest().createApkModule();
        apkModule.add(createSource(STORED, Archive.STORED));
        apkModule.add(createSource(DEFLATED, Archive.DEFLATED));
        apkModule.getUncompressedFiles().removePath("classes.dex");
        apkModule.updateUncompressedFiles();
        new ApkModuleXmlDecoder(apkModule).decode(dir);

        ApkModuleXmlEncoder encoder = new ApkModuleXmlEncoder();
        encoder.scanDirectory(dir);
        apkModule = ApkModule.readApkBytes(encoder.getApkModule().writeApkBytes());

        assertMethods(apkModule);
        assertMethod(Archive.DEFLATED, apkModule, "classes.dex");
        FileUtil.deleteDirectory(dir);
    }

    private static ApkModule createApkModule() {
        ApkModule apkModule = new ApkModule();
        apkModule.add(createSource(STORED, Archive.STORED));
        apkModule.add(createSource(DEFLATED, Archive.DEFLATED));
        return apkModule;
    }
    private static InputSource createSource(String path, int method) {
        InputSource inputSource = new ByteInputSource(new byte[1000], path);
        inputSource.setMethod(method);
        return inputSource;
    }
    private static void assertMethods(ApkModule apkModule) {
        assertMethod(Archive.STORED, apkModule, STORED);
        assertMethod(Archive.DEFLATED, apkModule, DEFLATED);
    }
    private static void assertMethod(int method, ApkModule apkModule, String path) {
        Assert.assertEquals(path, method, apkModule.getInputSource(path).getMethod());
    }
}
