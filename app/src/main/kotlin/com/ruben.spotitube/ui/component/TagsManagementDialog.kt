/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.TagEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun TagsManagementDialog(
    database: MusicDatabase,
    onDismiss: () -> Unit
) {
    val allTags by database.allTags().collectAsStateWithLifecycle(initialValue = emptyList())
    
    var showAddTagDialog by remember { mutableStateOf(false) }
    var tagToEdit by remember { mutableStateOf<TagEntity?>(null) }
    var showColorPicker by remember { mutableStateOf<TagEntity?>(null) }
    val coroutineScope = rememberCoroutineScope()

    if (showAddTagDialog) {
        AddEditTagDialog(
            tag = tagToEdit,
            onDismiss = {
                showAddTagDialog = false
                tagToEdit = null
            },
            onSave = { name, color ->
                coroutineScope.launch(Dispatchers.IO) {
                    if (tagToEdit != null) {
                        database.withTransaction {
                            update(tagToEdit!!.copy(name = name, color = color))
                        }
                    } else {
                        database.withTransaction {
                            insert(TagEntity(name = name, color = color))
                        }
                    }
                }
                showAddTagDialog = false
                tagToEdit = null
            }
        )
    }

    showColorPicker?.let { tag ->
        ColorPickerDialog(
            currentColor = tag.color,
            onDismiss = { showColorPicker = null },
            onColorSelected = { color ->
                coroutineScope.launch(Dispatchers.IO) {
                    database.withTransaction {
                        update(tag.copy(color = color))
                    }
                }
                showColorPicker = null
            }
        )
    }

    DefaultDialog(
        onDismiss = onDismiss,
        fillWidth = true,
        title = {
            Text(
                text = stringResource(R.string.manage_tags),
                style = AppTypography.sectionStyle,
                color = ArmoryDialogDefaults.titleColor
            )
        },
        buttons = {
            Button(
                onClick = onDismiss,
                colors = ArmoryDialogDefaults.buttonColors,
            ) {
                Text(stringResource(android.R.string.ok))
            }
        }
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing),
            verticalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing)
        ) {
            allTags.forEach { tag ->
                EditableTagChip(
                    tag = tag,
                    onEdit = {
                        tagToEdit = tag
                        showAddTagDialog = true
                    },
                    onColorClick = {
                        showColorPicker = tag
                    },
                    onRemove = {
                        coroutineScope.launch(Dispatchers.IO) {
                            database.withTransaction {
                                delete(tag)
                            }
                        }
                    }
                )
            }

            Surface(
                modifier = Modifier
                    .size(ArmoryDialogDefaults.addButtonSize)
                    .clip(ArmoryDialogDefaults.addButtonShape)
                    .clickable { showAddTagDialog = true },
                shape = ArmoryDialogDefaults.addButtonShape,
                color = ArmoryDialogDefaults.addButtonContainerColor,
                border = BorderStroke(ArmoryDialogDefaults.separatorChipBorderWidth, ArmoryDialogDefaults.addButtonBorderColor)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(ArmoryDialogDefaults.addButtonSize)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add),
                        contentDescription = stringResource(R.string.add_tag),
                        tint = ArmoryDialogDefaults.addButtonIconTint,
                        modifier = Modifier.size(ArmoryDialogDefaults.chipColorCircleSize)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddEditTagDialog(
    tag: TagEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var tagName by remember(tag) { mutableStateOf(tag?.name ?: "") }
    var selectedColor by remember(tag) { mutableStateOf(tag?.color ?: TagEntity.DEFAULT_COLORS[0]) }
    var showColorPicker by remember { mutableStateOf(false) }

    if (showColorPicker) {
        ColorPickerDialog(
            currentColor = selectedColor,
            onDismiss = { showColorPicker = false },
            onColorSelected = {
                selectedColor = it
                showColorPicker = false
            }
        )
    }

    DefaultDialog(
        onDismiss = onDismiss,
        title = {
            Text(
                text = if (tag == null) stringResource(R.string.add_tag) else stringResource(R.string.edit_tag),
                style = AppTypography.sectionStyle,
                color = ArmoryDialogDefaults.titleColor
            )
        },
        buttons = {
            TextButton(
                onClick = onDismiss,
                colors = ArmoryDialogDefaults.textButtonColors,
            ) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = ArmoryDialogDefaults.cancelButtonColor
                )
            }
            Spacer(modifier = Modifier.width(ArmoryDialogDefaults.buttonSpacing))
            Button(
                onClick = { onSave(tagName, selectedColor) },
                enabled = tagName.isNotBlank(),
                colors = ArmoryDialogDefaults.buttonColors,
            ) {
                Text(stringResource(R.string.save))
            }
        }
    ) {
        Column {
            OutlinedTextField(
                value = tagName,
                onValueChange = { tagName = it },
                label = { Text(stringResource(R.string.tag_name)) },
                singleLine = true,
                colors = ArmoryDialogDefaults.textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(ArmoryDialogDefaults.titleContentSpacerHeight))

            Text(
                text = stringResource(R.string.tag_color),
                style = AppTypography.labelStyle,
                color = ArmoryDialogDefaults.bodyColor
            )

            Spacer(modifier = Modifier.height(ArmoryDialogDefaults.smallSpacerHeight))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.buttonSpacing)
            ) {
                Box(
                    modifier = Modifier
                        .size(ArmoryDialogDefaults.colorPickerItemSize)
                        .clip(CircleShape)
                        .background(Color(selectedColor.toColorInt()))
                        .clickable { showColorPicker = true }
                )

                Text(
                    text = stringResource(R.string.tap_to_change_color),
                    style = AppTypography.captionStyle,
                    color = ArmoryDialogDefaults.secondaryTextColor
                )
            }
        }
    }
}

@Composable
private fun ColorPickerDialog(
    currentColor: String,
    onDismiss: () -> Unit,
    onColorSelected: (String) -> Unit
) {
    DefaultDialog(
        onDismiss = onDismiss,
        maxWidth = ArmoryDialogDefaults.colorPickerMaxWidth,
        title = {
            Text(
                text = stringResource(R.string.choose_color),
                style = AppTypography.sectionStyle,
                color = ArmoryDialogDefaults.titleColor
            )
        },
        buttons = {
            TextButton(
                onClick = onDismiss,
                colors = ArmoryDialogDefaults.textButtonColors,
            ) {
                Text(
                    text = stringResource(android.R.string.ok),
                    color = ArmoryDialogDefaults.confirmButtonColor
                )
            }
        }
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing),
            verticalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing),
            modifier = Modifier.fillMaxWidth()
        ) {
            TagEntity.DEFAULT_COLORS.forEach { color ->
                val isSelected = color == currentColor
                val size by animateDpAsState(
                    if (isSelected) ArmoryDialogDefaults.colorPickerSelectedItemSize else ArmoryDialogDefaults.colorPickerItemSize,
                    label = "colorSize"
                )

                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(Color(color.toColorInt()))
                        .clickable { onColorSelected(color) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.check),
                            contentDescription = null,
                            tint = ArmoryDialogDefaults.colorPickerCheckIconTint,
                            modifier = Modifier.size(ArmoryDialogDefaults.colorPickerCheckIconSize)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditableTagChip(
    tag: TagEntity,
    onEdit: () -> Unit,
    onColorClick: () -> Unit,
    onRemove: () -> Unit
) {
    val backgroundColor = remember(tag.color) {
        Color(tag.color.toColorInt()).copy(alpha = ArmoryDialogDefaults.chipAlpha)
    }
    val contentColor = remember(tag.color) {
        Color(tag.color.toColorInt())
    }

    Surface(
        shape = ArmoryDialogDefaults.chipShape,
        color = backgroundColor,
        border = BorderStroke(ArmoryDialogDefaults.chipBorderWidth, contentColor)
    ) {
        Row(
            modifier = Modifier.padding(ArmoryDialogDefaults.chipPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.tagChipEditableEndPadding)
        ) {
            Box(
                modifier = Modifier
                    .size(ArmoryDialogDefaults.chipColorCircleSize)
                    .clip(CircleShape)
                    .background(contentColor)
                    .clickable(onClick = onColorClick)
            )

            Text(
                text = tag.name,
                style = AppTypography.bodyStyle,
                color = contentColor,
                modifier = Modifier
                    .clip(ArmoryDialogDefaults.chipTextShape)
                    .clickable(onClick = onEdit)
                    .padding(horizontal = ArmoryDialogDefaults.tagChipEditableEndPadding)
            )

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
