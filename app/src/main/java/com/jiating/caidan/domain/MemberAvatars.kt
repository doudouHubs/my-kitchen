package com.jiating.caidan.domain

/**
 * 家人预制卡通头像：按家庭角色分组，每种角色 2–3 个造型。
 * [Member.avatarKey] 存造型标识（如 `father_2`），不含 `avatar_` 前缀。
 */
enum class FamilyRole(val id: String, val label: String) {
    FATHER("father", "爸爸"),
    MOTHER("mother", "妈妈"),
    GRANDPA("grandpa", "爷爷"),
    GRANDMA("grandma", "奶奶"),
    SON("son", "儿子"),
    DAUGHTER("daughter", "女儿"),
    CHILD("child", "小朋友"),
}

data class MemberAvatarOption(
    val key: String,
    val role: FamilyRole,
    val styleLabel: String,
)

object MemberAvatarCatalog {
    const val DEFAULT_KEY = "mother_1"

    val all: List<MemberAvatarOption> = listOf(
        MemberAvatarOption("father_1", FamilyRole.FATHER, "短发蓝衫"),
        MemberAvatarOption("father_2", FamilyRole.FATHER, "眼镜绿衫"),
        MemberAvatarOption("father_3", FamilyRole.FATHER, "络腮胡"),
        MemberAvatarOption("mother_1", FamilyRole.MOTHER, "长发红衫"),
        MemberAvatarOption("mother_2", FamilyRole.MOTHER, "耳环紫衫"),
        MemberAvatarOption("mother_3", FamilyRole.MOTHER, "发箍暖衫"),
        MemberAvatarOption("grandpa_1", FamilyRole.GRANDPA, "银发眼镜"),
        MemberAvatarOption("grandpa_2", FamilyRole.GRANDPA, "白须棕衫"),
        MemberAvatarOption("grandpa_3", FamilyRole.GRANDPA, "鸭舌帽"),
        MemberAvatarOption("grandma_1", FamilyRole.GRANDMA, "银发眼镜"),
        MemberAvatarOption("grandma_2", FamilyRole.GRANDMA, "围巾绿衫"),
        MemberAvatarOption("grandma_3", FamilyRole.GRANDMA, "耳环卡其"),
        MemberAvatarOption("son_1", FamilyRole.SON, "短发蓝衫"),
        MemberAvatarOption("son_2", FamilyRole.SON, "鸭舌帽绿衫"),
        MemberAvatarOption("son_3", FamilyRole.SON, "短发黄衫"),
        MemberAvatarOption("daughter_1", FamilyRole.DAUGHTER, "发箍粉衫"),
        MemberAvatarOption("daughter_2", FamilyRole.DAUGHTER, "耳环蓝衫"),
        MemberAvatarOption("daughter_3", FamilyRole.DAUGHTER, "长发紫衫"),
        MemberAvatarOption("child_1", FamilyRole.CHILD, "短发绿衫"),
        MemberAvatarOption("child_2", FamilyRole.CHILD, "发箍橙衫"),
        MemberAvatarOption("child_3", FamilyRole.CHILD, "鸭舌帽蓝衫"),
    )

    val rolesInOrder: List<FamilyRole> = FamilyRole.entries

    val grouped: List<Pair<FamilyRole, List<MemberAvatarOption>>> =
        rolesInOrder.map { role -> role to all.filter { it.role == role } }

    fun normalize(key: String): String {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return DEFAULT_KEY
        val withoutPrefix = trimmed.removePrefix("avatar_")
        return if (all.any { it.key == withoutPrefix }) withoutPrefix else DEFAULT_KEY
    }

    fun find(key: String): MemberAvatarOption =
        all.first { it.key == normalize(key) }
}
