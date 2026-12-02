package com.jiating.caidan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberAvatarCatalogTest {
    @Test
    fun eachRoleHasAtLeastThreeStyles() {
        MemberAvatarCatalog.grouped.forEach { (role, options) ->
            assertTrue("${role.label} should have >= 3 avatars", options.size >= 3)
        }
    }

    @Test
    fun catalogHasAtLeastTwentyAvatars() {
        assertTrue(MemberAvatarCatalog.all.size >= 20)
    }

    @Test
    fun normalizeAcceptsPrefixAndFallsBack() {
        assertEquals("father_2", MemberAvatarCatalog.normalize("avatar_father_2"))
        assertEquals("mother_1", MemberAvatarCatalog.normalize(""))
        assertEquals(MemberAvatarCatalog.DEFAULT_KEY, MemberAvatarCatalog.normalize("unknown_x"))
    }
}
