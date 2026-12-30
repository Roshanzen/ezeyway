package com.ezeyway.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.ezeyway.shared.generated.resources.Res
import com.ezeyway.shared.generated.resources.avatar_bakery
import com.ezeyway.shared.generated.resources.avatar_tea
import com.ezeyway.shared.generated.resources.avatar_user
import com.ezeyway.shared.generated.resources.ezeyway_logo_icon
import com.ezeyway.shared.generated.resources.ezeyway_title_logo
import com.ezeyway.shared.generated.resources.offer_bakery
import com.ezeyway.shared.generated.resources.offer_fashion
import com.ezeyway.shared.generated.resources.offer_grocery
import com.ezeyway.shared.generated.resources.offer_service
import com.ezeyway.shared.generated.resources.offer_tea
import com.ezeyway.shared.generated.resources.story_cafe
import org.jetbrains.compose.resources.painterResource

@Composable
fun ezeywayPhotoPainter(photoKey: String): Painter {
    val resource = when (photoKey) {
        "offer_bakery" -> Res.drawable.offer_bakery
        "offer_tea" -> Res.drawable.offer_tea
        "offer_grocery" -> Res.drawable.offer_grocery
        "offer_fashion" -> Res.drawable.offer_fashion
        "offer_service" -> Res.drawable.offer_service
        "story_cafe" -> Res.drawable.story_cafe
        "avatar_bakery" -> Res.drawable.avatar_bakery
        "avatar_tea" -> Res.drawable.avatar_tea
        "avatar_user" -> Res.drawable.avatar_user
        "ezeyway_logo_icon" -> Res.drawable.ezeyway_logo_icon
        "ezeyway_title_logo" -> Res.drawable.ezeyway_title_logo
        else -> Res.drawable.offer_bakery
    }
    return painterResource(resource)
}
