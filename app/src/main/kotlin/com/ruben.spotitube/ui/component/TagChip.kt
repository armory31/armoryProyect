/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.TagEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun PlaylistTagChips(
    database: MusicDatabase,
    playlistId: String,
    editable: Boolean = false,
    onTagClick: ((TagEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tags by database.playlistTags(playlistId).collectAsStateWithLifecycle(initialValue = emptyList())
    val coroutineScope = rememberCoroutineScope()

    if (tags.isNotEmpty()) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing),
            verticalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing)
        ) {
            tags.forEach { tag ->
                TagChip(
                    tag = tag,
                    editable = editable,
                    onClick = { onTagClick?.invoke(tag) },
                    onRemove = if (editable) {
                        {
                            coroutineScope.launch(Dispatchers.IO) {
                                database.withTransaction { removePlaylistTag(playlistId, tag.id) }
                            }
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
fun TagChip(
    tag: TagEntity,
    selected: Boolean = false,
    editable: Boolean = false,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val backgroundColor = remember(tag.color, selected) {
        if (selected) {
            Color(tag.color.toColorInt()).copy(alpha = ArmoryDialogDefaults.tagChipSelectedAlpha)
        } else {
            Color(tag.color.toColorInt()).copy(alpha = ArmoryDialogDefaults.tagChipUnselectedAlpha)
        }
    }
    
    val contentColor = remember(tag.color) {
        Color(tag.color.toColorInt())
    }

    val animatedBackgroundColor by animateColorAsState(
        targetValue = backgroundColor,
        label = "tagBackgroundColor"
    )

    Surface(
        shape = ArmoryDialogDefaults.chipShape,
        color = animatedBackgroundColor,
        border = BorderStroke(
            width = if (selected) ArmoryDialogDefaults.selectedChipBorderWidth else ArmoryDialogDefaults.chipBorderWidth,
            color = contentColor
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .clip(ArmoryDialogDefaults.chipShape)
                .then(
                    if (onClick != null) Modifier.clickable(onClick = onClick)
                    else Modifier
                )
                .padding(
                    start = ArmoryDialogDefaults.tagChipStartPadding,
                    end = if (editable && onRemove != null) ArmoryDialogDefaults.tagChipEditableEndPadding else ArmoryDialogDefaults.tagChipDefaultEndPadding,
                    top = ArmoryDialogDefaults.tagChipVerticalPadding,
                    bottom = ArmoryDialogDefaults.tagChipVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.tagChipSpacing)
        ) {
            Box(
                modifier = Modifier
                    .size(ArmoryDialogDefaults.tagChipColorCircleSize)
                    .clip(CircleShape)
                    .background(contentColor),
                contentAlignment = Alignment.Center
            )
            {
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.check),
                        contentDescription = null,
                        tint = ArmoryDialogDefaults.colorPickerCheckIconTint,
                        modifier = Modifier.size(ArmoryDialogDefaults.tagChipCheckIconSize)
                    )
                }
            }

            Text(
                text = tag.name,
                style = AppTypography.bodyStyle,
                color = contentColor
            )

            if (editable && onRemove != null) {
                Spacer(modifier = Modifier.width(ArmoryDialogDefaults.tagChipRemoveSpacerWidth))
                
                Box(
                    modifier = Modifier
                        .size(ArmoryDialogDefaults.chipRemoveButtonSize)
                        .clip(ArmoryDialogDefaults.chipRemoveShape)
                        .clickable(onClick = onRemove)
                        .background(contentColor.copy(alpha = ArmoryDialogDefaults.chipAlpha)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(ArmoryDialogDefaults.chipRemoveIconSize)
                    )
                }
            }
        }
    }
}

@Composable
fun TagsFilterChips(
    database: MusicDatabase,
    selectedTags: Set<String>,
    onTagToggle: (TagEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val allTags by database.allTags().collectAsStateWithLifecycle(initialValue = emptyList())

    if (allTags.isNotEmpty()) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing),
            verticalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing)
        ) {
            allTags.forEach { tag ->
                TagChip(
                    tag = tag,
                    selected = tag.id in selectedTags,
                    onClick = { onTagToggle(tag) }
                )
            }
        }
    }
}
