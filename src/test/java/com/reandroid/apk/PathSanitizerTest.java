package com.reandroid.apk;

import com.reandroid.TestUtils;
import com.reandroid.archive.ByteInputSource;
import com.reandroid.arsc.chunk.PackageBlock;
import com.reandroid.arsc.chunk.TableBlock;
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock;
import com.reandroid.arsc.value.Entry;
import com.reandroid.utils.io.FileUtil;
import org.junit.Assert;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class PathSanitizerTest {

    // Referenced by resource entries
    private static final String[] RES_PATHS = new String[]{
            "assets/ap4-eap/C|71lAOo+IcoL.js_.js",
            "res/a:b.bin",
            "res/aux.bin",
            "res/con/a.bin",
            "res/dot./a.bin"
    };
    private static final String[] ROOT_PATHS = new String[]{
            "assets/a|b.js",
            "assets/nul.js",
            "assets/dot.",
            "lib/arm64-v8a/a:b.so"
    };
    private static final String PORTABLE = "res/file (1).bin";

    @Test
    public void testRaw() throws IOException {
        ApkModule apkModule = createApkModule();
        test("raw", new ApkModuleRawDecoder(apkModule), new ApkModuleRawEncoder());
    }
    @Test
    public void testJson() throws IOException {
        ApkModule apkModule = createApkModule();
        test("json", new ApkModuleJsonDecoder(apkModule), new ApkModuleJsonEncoder());
    }
    @Test
    public void testJsonSplit() throws IOException {
        ApkModule apkModule = createApkModule();
        test("json_split", new ApkModuleJsonDecoder(apkModule, true), new ApkModuleJsonEncoder());
    }
    @Test
    public void testXmlKeepResPath() throws IOException {
        ApkModuleXmlDecoder decoder = new ApkModuleXmlDecoder(createApkModule());
        decoder.setKeepResPath(true);
        test("xml", decoder, new ApkModuleXmlEncoder());
    }

    private void test(String name, ApkModuleDecoder decoder, ApkModuleEncoder encoder) throws IOException {
        File dir = new File(TestUtils.getTempDir(), "path_sanitizer_" + name);
        FileUtil.deleteDirectory(dir);
        decoder.decode(dir);
        List<File> files = ApkUtil.recursiveFiles(dir);
        boolean portableFound = false;
        for (File file : files) {
            String path = ApkUtil.toArchivePath(dir, file);
            portableFound = portableFound || path.endsWith(PORTABLE);
            Assert.assertFalse(path, path.matches(".*[<>:\"|?*\\\\].*"));
            Assert.assertFalse(path, path.matches("(?i)(.*/)?(aux|con|nul)([./].*)?"));
            Assert.assertFalse(path, path.matches(".*[. ](/.*)?"));
        }
        Assert.assertTrue("Portable path is kept", portableFound);

        encoder.scanDirectory(dir);
        ApkModule apkModule = ApkModule.readApkBytes(encoder.getApkModule().writeApkBytes());
        for (String path : ROOT_PATHS) {
            Assert.assertTrue(path, apkModule.containsFile(path));
        }
        for (int i = 0; i < RES_PATHS.length; i++) {
            Assert.assertTrue(RES_PATHS[i], apkModule.containsFile(RES_PATHS[i]));
            Entry entry = apkModule.getTableBlock().pickOne()
                    .getEntry("", "raw", "file_" + i);
            Assert.assertEquals(RES_PATHS[i], entry.getResValue().getDataAsString());
        }
        FileUtil.deleteDirectory(dir);
    }
    private static ApkModule createApkModule() throws IOException {
        ApkModule apkModule = new ApkModule();
        TableBlock tableBlock = new TableBlock();
        PackageBlock packageBlock = tableBlock.newPackage(
                TestUtils.MAIN_PACKAGE_ID, TestUtils.MAIN_PACKAGE_NAME);
        apkModule.setTableBlock(tableBlock);
        AndroidManifestBlock manifestBlock = new AndroidManifestBlock();
        manifestBlock.setPackageName(TestUtils.MAIN_PACKAGE_NAME);
        apkModule.setManifest(manifestBlock);
        for (int i = 0; i < RES_PATHS.length; i++) {
            packageBlock.getOrCreate("", "raw", "file_" + i).setDataAsString(RES_PATHS[i]);
            apkModule.add(createSource(RES_PATHS[i]));
        }
        packageBlock.getOrCreate("", "raw", "portable").setDataAsString(PORTABLE);
        apkModule.add(createSource(PORTABLE));
        for (String path : ROOT_PATHS) {
            apkModule.add(createSource(path));
        }
        return ApkModule.readApkBytes(apkModule.writeApkBytes());
    }
    private static ByteInputSource createSource(String path) {
        return new ByteInputSource(new byte[]{1, 2, 3}, path);
    }
}
