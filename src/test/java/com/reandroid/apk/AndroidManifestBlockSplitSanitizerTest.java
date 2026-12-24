package com.reandroid.apk;

import com.reandroid.app.AndroidManifest;
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock;
import com.reandroid.arsc.chunk.xml.ResXmlElement;
import org.junit.Assert;
import org.junit.Test;

public class AndroidManifestBlockSplitSanitizerTest {

    @Test
    public void testRemovesSplitNameOfComponents() {
        AndroidManifestBlock manifest = createManifest();
        ResXmlElement activity = manifest.getMainActivity();
        activity.getOrCreateAndroidAttribute(
                AndroidManifest.NAME_splitName, AndroidManifest.ID_splitName)
                .setDataAsString("feature");

        Assert.assertTrue(new AndroidManifestBlockSplitSanitizer().sanitize(manifest));

        Assert.assertNull(activity.searchAttributeByResourceId(AndroidManifest.ID_splitName));
        Assert.assertEquals("com.example.MainActivity", manifest.getMainActivityClassName());
    }

    @Test
    public void testAddElement() {
        AndroidManifestBlock manifest = createManifest();
        manifest.addUsesPermission("android.permission.INTERNET");

        AndroidManifestBlockSplitSanitizer sanitizer = new AndroidManifestBlockSplitSanitizer()
                .addElement(AndroidManifest.PATH_MANIFEST.element(AndroidManifest.TAG_uses_permission));

        Assert.assertTrue(sanitizer.sanitize(manifest));
        Assert.assertTrue(manifest.getUsesPermissions().isEmpty());
        Assert.assertNotNull(manifest.getMainActivity());
    }

    private static AndroidManifestBlock createManifest() {
        AndroidManifestBlock manifest = new AndroidManifestBlock();
        manifest.setPackageName("com.example");
        manifest.setMainActivityClassName("com.example.MainActivity");
        return manifest;
    }
}
