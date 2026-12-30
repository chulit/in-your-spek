package id.yourspec.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.yourspec.app.data.util.BrandInfo
import id.yourspec.app.data.util.DeviceBrandStyle

/**
 * Renders a brand/vendor logo badge using real bundled Vector Drawable XML
 * or transparent WebP assets, falling back to a styled text badge for unknown vendors.
 */
@Composable
fun BrandLogoBadge(
    style: DeviceBrandStyle,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    minWidth: Dp = 64.dp,
    cornerRadius: Dp = 12.dp,
    italicFallback: Boolean = false
) {
    val logoRes = style.logoRes
    val shape = RoundedCornerShape(cornerRadius)
    val badgeWidth = minWidth.coerceAtLeast(68.dp)

    when {
        logoRes != null && style.logoFullBleed -> {
            Box(
                modifier = modifier
                    .width(badgeWidth)
                    .height(height)
                    .clip(shape)
                    .background(Color(style.badgeBgColor)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = style.badgeText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        logoRes != null && style.logoTintable -> {
            Box(
                modifier = modifier
                    .width(badgeWidth)
                    .height(height)
                    .clip(shape)
                    .background(Color(style.badgeBgColor))
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = shape
                    )
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = style.badgeText,
                    colorFilter = ColorFilter.tint(Color(style.badgeTextColor)),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        logoRes != null -> {
            Box(
                modifier = modifier
                    .width(badgeWidth)
                    .height(height)
                    .clip(shape)
                    .background(Color.White)
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = shape
                    )
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = style.badgeText,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        else -> {
            Box(
                modifier = modifier
                    .widthIn(min = minWidth)
                    .height(height)
                    .clip(shape)
                    .background(Color(style.badgeBgColor))
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = shape
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = style.badgeText,
                    color = Color(style.badgeTextColor),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = if (italicFallback) FontStyle.Italic else FontStyle.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Renders the bundled image logo matching the device's Android API level:
 * Android 14 / 15 / 16 / 17 official WebP assets with no white ring/border,
 * or the Android robot vector for older versions.
 */
@Composable
fun AndroidVersionLogoBadge(
    sdkInt: Int,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    val logoRes = BrandInfo.androidLogoRes(sdkInt)
    val isWordmark = sdkInt == 35
    val isVector = sdkInt < 34

    when {
        isWordmark -> {
            Box(
                modifier = modifier
                    .height(size * 0.56f)
                    .widthIn(min = size * 1.45f, max = size * 1.9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = "Android 15",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        isVector -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
                    .padding(size * 0.22f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = logoRes),
                    contentDescription = "Android",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        else -> {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = "Android API $sdkInt",
                contentScale = ContentScale.Fit,
                modifier = modifier.size(size)
            )
        }
    }
}
