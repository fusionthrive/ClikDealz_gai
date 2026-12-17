package com.dealhub.shopping.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ClikDealzWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

data class AdaptiveLayoutInfo(
    val widthClass: ClikDealzWidthClass = ClikDealzWidthClass.COMPACT,
    val availableWidth: Dp = 390.dp,
    val horizontalPadding: Dp = 16.dp,
    val gridMinCardWidth: Dp = 168.dp,
    val dealColumns: Int = 2,
    val maxContentWidth: Dp = 1320.dp
) {
    val isCompact: Boolean get() = widthClass == ClikDealzWidthClass.COMPACT
    val isMedium: Boolean get() = widthClass == ClikDealzWidthClass.MEDIUM
    val isExpanded: Boolean get() = widthClass == ClikDealzWidthClass.EXPANDED
    val isTabletOrDesktop: Boolean get() = widthClass != ClikDealzWidthClass.COMPACT
}

fun computeAdaptiveLayout(maxWidth: Dp): AdaptiveLayoutInfo = when {
    maxWidth >= 840.dp -> AdaptiveLayoutInfo(
        widthClass = ClikDealzWidthClass.EXPANDED,
        availableWidth = maxWidth,
        horizontalPadding = 24.dp,
        gridMinCardWidth = 210.dp,
        dealColumns = if (maxWidth >= 1160.dp) 4 else 3,
        maxContentWidth = 1360.dp
    )
    maxWidth >= 600.dp -> AdaptiveLayoutInfo(
        widthClass = ClikDealzWidthClass.MEDIUM,
        availableWidth = maxWidth,
        horizontalPadding = 20.dp,
        gridMinCardWidth = 186.dp,
        dealColumns = 3,
        maxContentWidth = 1040.dp
    )
    else -> AdaptiveLayoutInfo(
        widthClass = ClikDealzWidthClass.COMPACT,
        availableWidth = maxWidth,
        horizontalPadding = 16.dp,
        gridMinCardWidth = 162.dp,
        dealColumns = 2,
        maxContentWidth = 600.dp
    )
}

val LocalAdaptiveLayout = staticCompositionLocalOf { AdaptiveLayoutInfo() }

@Composable
fun ProvideAdaptiveLayout(
    modifier: Modifier = Modifier.fillMaxSize(),
    content: @Composable (AdaptiveLayoutInfo) -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val info = computeAdaptiveLayout(maxWidth)
        CompositionLocalProvider(LocalAdaptiveLayout provides info) {
            content(info)
        }
    }
}

fun Modifier.adaptiveCenteredWidth(maxWidth: Dp = 1320.dp): Modifier =
    this
        .fillMaxWidth()
        .widthIn(max = maxWidth)

val AlignmentCenterHorizontally = Alignment.CenterHorizontally
