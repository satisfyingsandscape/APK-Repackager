package dev.apk.repackager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageIdGeneratorTest {
    @Test
    fun suggestsCloneSuffixForValidPackage() {
        assertEquals("com.example.app.clone", PackageIdGenerator.suggest("com.example.app"))
    }

    @Test
    fun fallsBackWhenOriginalCannotProduceValidPackage() {
        assertEquals("app.repackaged.clone", PackageIdGenerator.suggest("Not a package"))
    }

    @Test
    fun acceptsAndroidStyleReverseDomainIds() {
        assertTrue(PackageIdGenerator.isValid("com.example.clone"))
        assertTrue(PackageIdGenerator.isValid("org.example_app.clone2"))
    }

    @Test
    fun rejectsMalformedIds() {
        assertFalse(PackageIdGenerator.isValid("example"))
        assertFalse(PackageIdGenerator.isValid("com..clone"))
        assertFalse(PackageIdGenerator.isValid("com.example-name.clone"))
        assertFalse(PackageIdGenerator.isValid("com.2example.clone"))
    }
}
