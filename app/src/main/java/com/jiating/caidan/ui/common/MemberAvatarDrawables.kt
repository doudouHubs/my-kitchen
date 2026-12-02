package com.jiating.caidan.ui.common

import androidx.annotation.DrawableRes
import com.jiating.caidan.R
import com.jiating.caidan.domain.MemberAvatarCatalog

@DrawableRes
fun memberAvatarDrawableRes(avatarKey: String): Int {
    return when (MemberAvatarCatalog.normalize(avatarKey)) {
        "father_1" -> R.drawable.avatar_father_1
        "father_2" -> R.drawable.avatar_father_2
        "father_3" -> R.drawable.avatar_father_3
        "mother_1" -> R.drawable.avatar_mother_1
        "mother_2" -> R.drawable.avatar_mother_2
        "mother_3" -> R.drawable.avatar_mother_3
        "grandpa_1" -> R.drawable.avatar_grandpa_1
        "grandpa_2" -> R.drawable.avatar_grandpa_2
        "grandpa_3" -> R.drawable.avatar_grandpa_3
        "grandma_1" -> R.drawable.avatar_grandma_1
        "grandma_2" -> R.drawable.avatar_grandma_2
        "grandma_3" -> R.drawable.avatar_grandma_3
        "son_1" -> R.drawable.avatar_son_1
        "son_2" -> R.drawable.avatar_son_2
        "son_3" -> R.drawable.avatar_son_3
        "daughter_1" -> R.drawable.avatar_daughter_1
        "daughter_2" -> R.drawable.avatar_daughter_2
        "daughter_3" -> R.drawable.avatar_daughter_3
        "child_1" -> R.drawable.avatar_child_1
        "child_2" -> R.drawable.avatar_child_2
        "child_3" -> R.drawable.avatar_child_3
        else -> R.drawable.avatar_mother_1
    }
}
