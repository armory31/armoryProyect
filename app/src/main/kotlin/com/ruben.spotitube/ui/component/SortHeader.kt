/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component
import com.ruben.spotitube.AppTypography

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.R
import com.ruben.spotitube.constants.PlaylistSongSortType
import com.ruben.spotitube.constants.PlaylistSortType

@Composable
inline fun <reified T : Enum<T>> SortHeader(
    sortType: T,
    sortDescending: Boolean,
    crossinline onSortTypeChange: (T) -> Unit,
    crossinline onSortDescendingChange: (Boolean) -> Unit,
    crossinline sortTypeText: (T) -> Int,
    modifier: Modifier = Modifier,
    showDescending: Boolean? = true,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(vertical = 8.dp),
    ) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, ArmoryColors.Gold2.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .background(ArmoryColors.SurfaceElevated)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false),
                    ) {
                        menuExpanded = !menuExpanded
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(sortTypeText(sortType)),
                    color = ArmoryColors.TextGold,
                    style = AppTypography.labelStyle,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = ArmoryColors.Gold2,
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.widthIn(min = 172.dp),
            ) {
                enumValues<T>().forEach { type ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(sortTypeText(type)),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                painter =
                                painterResource(
                                    if (sortType == type) {
                                        R.drawable.radio_button_checked
                                    } else {
                                        R.drawable.radio_button_unchecked
                                    },
                                ),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onSortTypeChange(type)
                            menuExpanded = false
                        },
                    )
                }
            }
        }

        if (showDescending == true) {
            val allowDescending =
                when (sortType) {
                    is PlaylistSongSortType -> sortType != PlaylistSongSortType.CUSTOM
                    is PlaylistSortType -> sortType != PlaylistSortType.CUSTOM
                    else -> true
                }

            if (allowDescending) {
                ResizableIconButton(
                    icon = if (sortDescending) R.drawable.arrow_downward else R.drawable.arrow_upward,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                    Modifier
                        .size(32.dp)
                        .padding(8.dp),
                    onClick = { onSortDescendingChange(!sortDescending) },
                )
            }
        }
    }
}
