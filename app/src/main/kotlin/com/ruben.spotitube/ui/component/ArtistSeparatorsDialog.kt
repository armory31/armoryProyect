/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R

@Composable
fun ArtistSeparatorsDialog(
    currentSeparators: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val separatorsList = remember(currentSeparators) {
        currentSeparators.toList().map { it.toString() }.toMutableStateList()
    }
    
    var showAddSymbolDialog by remember { mutableStateOf(false) }
    var newSymbolInput by remember { mutableStateOf("") }

    if (showAddSymbolDialog) {
        DefaultDialog(
            onDismiss = { showAddSymbolDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.add_symbol),
                    style = AppTypography.sectionStyle,
                    color = ArmoryDialogDefaults.titleColor
                )
            },
            buttons = {
                TextButton(
                    onClick = {
                        newSymbolInput = ""
                        showAddSymbolDialog = false
                    },
                    colors = ArmoryDialogDefaults.textButtonColors,
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                        color = ArmoryDialogDefaults.cancelButtonColor
                    )
                }
                Spacer(modifier = Modifier.width(ArmoryDialogDefaults.buttonSpacing))
                Button(
                    onClick = {
                        if (newSymbolInput.isNotEmpty() && !separatorsList.contains(newSymbolInput)) {
                            separatorsList.add(newSymbolInput)
                        }
                        newSymbolInput = ""
                        showAddSymbolDialog = false
                    },
                    enabled = newSymbolInput.isNotEmpty(),
                    colors = ArmoryDialogDefaults.buttonColors,
                ) {
                    Text(stringResource(R.string.add_symbol))
                }
            }
        ) {
            OutlinedTextField(
                value = newSymbolInput,
                onValueChange = {
                    if (it.length <= 1) {
                        newSymbolInput = it
                    }
                },
                label = { Text(stringResource(R.string.enter_symbol)) },
                singleLine = true,
                colors = ArmoryDialogDefaults.textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    DefaultDialog(
        onDismiss = onDismiss,
        fillWidth = true,
        title = {
            Text(
                text = stringResource(R.string.artist_separators),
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
                onClick = { onSave(separatorsList.joinToString("")) },
                colors = ArmoryDialogDefaults.buttonColors,
            ) {
                Text(stringResource(R.string.save))
            }
        }
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing),
            verticalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.chipSpacing)
        ) {
            separatorsList.forEach { symbol ->
                SeparatorChip(
                    symbol = symbol,
                    onRemove = { separatorsList.remove(symbol) }
                )
            }

            Surface(
                modifier = Modifier
                    .size(ArmoryDialogDefaults.addButtonSize)
                    .clip(ArmoryDialogDefaults.addButtonShape)
                    .clickable { showAddSymbolDialog = true },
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
                        contentDescription = stringResource(R.string.add_symbol),
                        tint = ArmoryDialogDefaults.addButtonIconTint,
                        modifier = Modifier.size(ArmoryDialogDefaults.chipColorCircleSize)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeparatorChip(
    symbol: String,
    onRemove: () -> Unit
) {
    Surface(
        shape = ArmoryDialogDefaults.chipShape,
        color = ArmoryDialogDefaults.chipContainerColor,
        border = BorderStroke(ArmoryDialogDefaults.separatorChipBorderWidth, ArmoryDialogDefaults.chipBorderColor)
    ) {
        Row(
            modifier = Modifier.padding(ArmoryDialogDefaults.separatorChipPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "\"$symbol\"",
                style = AppTypography.bodyStyle,
                color = ArmoryDialogDefaults.chipContentColor
            )
            
            Spacer(modifier = Modifier.width(ArmoryDialogDefaults.tagChipEditableEndPadding))
            
            Box(
                modifier = Modifier
                    .size(ArmoryDialogDefaults.chipRemoveButtonSize)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .background(ArmoryDialogDefaults.chipRemoveBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = null,
                    tint = ArmoryDialogDefaults.chipContentColor,
                    modifier = Modifier.size(ArmoryDialogDefaults.chipRemoveIconSize)
                )
            }
        }
    }
}
