package com.argos.files.data

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaPermissionPolicyTest {
    @Test
    fun legacyAndroidUsesSharedStorageReadPermission() {
        assertEquals(
            setOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            MediaPermissionPolicy.requiredPermissions(MediaKind.IMAGE, 32)
        )
        assertEquals(
            setOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            MediaPermissionPolicy.requiredPermissions(MediaKind.AUDIO, 32)
        )
    }

    @Test
    fun android13UsesGranularMediaPermissions() {
        assertEquals(
            setOf(Manifest.permission.READ_MEDIA_IMAGES),
            MediaPermissionPolicy.requiredPermissions(MediaKind.IMAGE, 33)
        )
        assertEquals(
            setOf(Manifest.permission.READ_MEDIA_VIDEO),
            MediaPermissionPolicy.requiredPermissions(MediaKind.VIDEO, 33)
        )
        assertEquals(
            setOf(Manifest.permission.READ_MEDIA_AUDIO),
            MediaPermissionPolicy.requiredPermissions(MediaKind.AUDIO, 33)
        )
    }

    @Test
    fun android14IncludesSelectedVisualMediaPermission() {
        assertEquals(
            setOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            MediaPermissionPolicy.requiredPermissions(MediaKind.IMAGE, 34)
        )
        assertEquals(
            setOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            MediaPermissionPolicy.requiredPermissions(MediaKind.VIDEO, 34)
        )
        assertEquals(
            setOf(Manifest.permission.READ_MEDIA_AUDIO),
            MediaPermissionPolicy.requiredPermissions(MediaKind.AUDIO, 34)
        )
    }
}
