package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveAvatarSize
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveHeroHeader
import com.muthukumar.weave.components.WeaveHeroStat
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMetaChip
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveToggleButton
import com.muthukumar.weave.templates.WeaveProfileScreen
import com.muthukumar.weave.templates.WeaveScreenStatus

private data class RecipePost(val id: Int, val text: String, val meta: String, val likes: String)
private data class RecipeLike(val id: Int, val name: String, val on: String)

private val ananyaPosts = listOf(
    RecipePost(1, "Tried the new filter coffee at Mylapore — ₹120 well spent.", "2h · Chennai", "128 likes"),
    RecipePost(2, "கொடைக்கானல் பயணம்: மலைகள், மூடுபனி, நல்ல சூப். Stay was ₹4,200 a night.", "Yesterday", "204 likes"),
    RecipePost(3, "दिवाली की तैयारी शुरू: सजावट ₹2,500 और मिठाई ₹800.", "3 Dec", "96 likes"),
)

private val ananyaLikes = listOf(
    RecipeLike(1, "Divya Ramesh", "Liked “கொடைக்கானல் பயணம்”"),
    RecipeLike(2, "अर्जुन शर्मा", "Liked “Tried the new filter coffee at Mylapore”"),
    RecipeLike(3, "Meera Krishnan", "Liked “दिवाली की तैयारी शुरू”"),
)

/**
 * Recipe: a person's profile. A hero with cover photo, avatar, stats, Follow and Message actions; Posts and Likes
 * tabs over lists; ₹ amounts and Tamil and Hindi posts.
 */
@Composable
internal fun WeaveProfileScreenRecipe(onBack: () -> Unit = {}) {
    var selected by remember { mutableStateOf("Posts") }
    var following by remember { mutableStateOf(false) }
    var editPhoto by remember { mutableStateOf(false) }
    val postsTab = WeaveTab("Posts", icon = Weave.icons.grid)
    val likesTab = WeaveTab("Likes", icon = Weave.icons.heart)
    WeaveProfileScreen(
        name = "Ananya Iyer",
        onBack = onBack,
        status = WeaveScreenStatus.Content,
        header = {
            WeaveHeroHeader(
                title = "Ananya Iyer",
                subtitle = "Food writer · Chennai",
                leading = {
                    WeaveAvatar(
                        name = "Ananya Iyer",
                        size = WeaveAvatarSize.Xl,
                        onEdit = { editPhoto = true },
                    )
                },
                media = {
                    WeaveSurface(
                        Modifier.fillMaxSize(),
                        ground = Weave.colors.accentSubtle,
                        contentAlignment = Alignment.Center,
                    ) {
                        WeaveIcon(Weave.icons.photo, contentDescription = null, tint = Weave.colors.accentText, size = Weave.size.iconXl)
                    }
                },
                meta = { WeaveMetaChip("Chennai, Tamil Nadu", icon = Weave.icons.mapPin) },
                stats = listOf(
                    WeaveHeroStat("Posts", "128"),
                    WeaveHeroStat("Followers", "12.4K"),
                    WeaveHeroStat("Following", "312"),
                ),
                actions = {
                    WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following")
                    WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                },
            )
        },
        tabs = listOf("Posts", "Likes"),
        selectedTab = selected,
        onTabSelect = { selected = it },
        tab = { label -> if (label == "Posts") postsTab else likesTab },
        actions = {
            WeaveIconButton(Weave.icons.settings, "Profile settings", {})
        },
        page = { label ->
            if (label == "Posts") {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = Weave.space.space4, bottom = Weave.space.sectionGap),
                    verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                ) {
                    items(ananyaPosts, key = { it.id }) { post ->
                        WeaveCard(Modifier.padding(horizontal = Weave.space.screenGutter).fillMaxWidth()) {
                            WeaveText(post.text, style = Weave.type.body)
                            WeaveText(post.meta, style = Weave.type.caption, color = Weave.colors.textSecondary)
                            WeaveText(post.likes, style = Weave.type.caption, color = Weave.colors.textSecondary)
                        }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = Weave.space.space4, bottom = Weave.space.sectionGap),
                ) {
                    items(ananyaLikes, key = { it.id }) { like ->
                        WeaveListRow(
                            like.name,
                            subtitle = like.on,
                            leading = { WeaveAvatar(like.name, size = WeaveAvatarSize.Md) },
                        )
                    }
                }
            }
        },
    )
    WeaveDialog(
        visible = editPhoto,
        onDismiss = { editPhoto = false },
        title = "Change profile photo",
        text = "Choose a new photo from your camera or gallery.",
        confirmText = "Choose photo",
        onConfirm = { editPhoto = false },
    )
}
