/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.constants.ALL_SELECTABLE_COUNTRY_CODES
import com.ruben.spotitube.constants.RegionGroup
import com.ruben.spotitube.constants.getCountryDisplayName

@Composable
fun RegionGroupsEditorDialog(
    groups: List<RegionGroup>,
    onConfirm: (List<RegionGroup>) -> Unit,
    onDismiss: () -> Unit,
) {
    var tempGroups by remember(groups) { mutableStateOf(groups) }
    var editingGroupIndex by remember { mutableStateOf<Int?>(null) }

    val untitledGroupStr = stringResource(R.string.untitled_group)
    val defaultGroupNameFormat = stringResource(R.string.default_group_name_format)

    // Sub-diálogo para seleccionar países de un grupo
    editingGroupIndex?.let { index ->
        val group = tempGroups.getOrNull(index)
        if (group != null) {
            var selectedCodes by remember(group.codes) { mutableStateOf(group.codes.toSet()) }
            DefaultDialog(
                onDismiss = { editingGroupIndex = null },
                title = {
                    Text(
                        text = stringResource(R.string.region_group_countries_count, group.name.ifBlank { untitledGroupStr }),
                        style = AppTypography.titleStyle,
                        color = ArmoryDialogDefaults.titleColor
                    )
                },
                buttons = {
                    TextButton(
                        onClick = { editingGroupIndex = null },
                        colors = ArmoryDialogDefaults.textButtonColors
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(ArmoryDialogDefaults.buttonSpacing))
                    Button(
                        onClick = {
                            tempGroups = tempGroups.toMutableList().apply {
                                this[index] = this[index].copy(codes = selectedCodes.toList())
                            }
                            editingGroupIndex = null
                        },
                        colors = ArmoryDialogDefaults.buttonColors
                    ) {
                        Text(stringResource(R.string.ok))
                    }
                }
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = ArmoryDialogDefaults.reviewDialogMaxHeight)
                ) {
                    items(
                        items = ALL_SELECTABLE_COUNTRY_CODES,
                        key = { it }
                    ) { code ->
                        val isChecked = code in selectedCodes
                        val name = getCountryDisplayName(code)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCodes = if (isChecked) selectedCodes - code else selectedCodes + code
                                }
                                .padding(ArmoryDialogDefaults.regionGroupItemPadding)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                colors = ArmoryDialogDefaults.checkboxColors,
                                onCheckedChange = { checked ->
                                    selectedCodes = if (checked) selectedCodes + code else selectedCodes - code
                                }
                            )
                            Spacer(modifier = Modifier.width(ArmoryDialogDefaults.regionGroupRowSpacerWidth))
                            Text(
                                text = if (name.equals(code, ignoreCase = true)) code else "$name ($code)",
                                style = AppTypography.bodyStyle,
                                color = ArmoryDialogDefaults.bodyColor
                            )
                        }
                    }
                }
            }
        }
    }

    // Diálogo principal
    val isApplyEnabled = tempGroups.isNotEmpty() &&
            tempGroups.none { it.name.isBlank() } &&
            tempGroups.none { it.codes.isEmpty() }

    DefaultDialog(
        onDismiss = onDismiss,
        fillWidth = true,
        title = {
            Text(
                text = stringResource(R.string.select_countries),
                style = AppTypography.headlineStyle,
                color = ArmoryDialogDefaults.titleColor
            )
        },
        buttons = {
            TextButton(
                onClick = onDismiss,
                colors = ArmoryDialogDefaults.textButtonColors
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(modifier = Modifier.width(ArmoryDialogDefaults.buttonSpacing))
            Button(
                onClick = { onConfirm(tempGroups) },
                enabled = isApplyEnabled,
                colors = ArmoryDialogDefaults.buttonColors
            ) {
                Text(stringResource(R.string.apply))
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.regionGroupItemSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = ArmoryDialogDefaults.assignPlaylistsMaxHeight)
            ) {
                itemsIndexed(
                    items = tempGroups,
                    key = { _, item -> item.id }
                ) { index, group ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = ArmoryDialogDefaults.containerColor
                        ),
                        shape = ArmoryDialogDefaults.regionGroupCardShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(ArmoryDialogDefaults.regionGroupCardPadding)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = group.name,
                                    onValueChange = { newName ->
                                        tempGroups = tempGroups.toMutableList().apply {
                                            this[index] = this[index].copy(name = newName)
                                        }
                                    },
                                    label = { Text(stringResource(R.string.group_name)) },
                                    singleLine = true,
                                    colors = ArmoryDialogDefaults.textFieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        tempGroups = tempGroups.toMutableList().apply {
                                            removeAt(index)
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = stringResource(R.string.delete_group),
                                        tint = ArmoryDialogDefaults.errorColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(ArmoryDialogDefaults.regionGroupSmallSpacer))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val summaryText = if (group.codes.isEmpty()) {
                                    stringResource(R.string.no_countries_selected)
                                } else {
                                    group.codes.joinToString(", ") { getCountryDisplayName(it) }
                                }
                                Text(
                                    text = summaryText,
                                    style = AppTypography.captionStyle,
                                    color = ArmoryDialogDefaults.secondaryTextColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(ArmoryDialogDefaults.regionGroupItemSpacing))
                                OutlinedButton(
                                    onClick = { editingGroupIndex = index },
                                    colors = ArmoryDialogDefaults.outlinedButtonColors
                                ) {
                                    Text(stringResource(R.string.region_group_countries_count, group.codes.size.toString()))
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            tempGroups = tempGroups + RegionGroup(
                                name = String.format(defaultGroupNameFormat, tempGroups.size + 1),
                                codes = emptyList()
                            )
                        },
                        colors = ArmoryDialogDefaults.outlinedButtonColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ArmoryDialogDefaults.regionGroupAddButtonTopPadding)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add),
                            contentDescription = null,
                            modifier = Modifier.size(ArmoryDialogDefaults.regionGroupAddButtonIconSize)
                        )
                        Spacer(modifier = Modifier.width(ArmoryDialogDefaults.regionGroupItemSpacing))
                        Text(stringResource(R.string.add_group))
                    }
                }
            }
        }
    }
}
