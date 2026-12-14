package com.ruben.spotitube.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.playback.DownloadProgress

@Composable
internal fun DownloadProgressPopup(
    progress: DownloadProgress,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = ArmoryDialogDefaults.popupShape,
        color = ArmoryDialogDefaults.containerColor,
        tonalElevation = ArmoryDialogDefaults.tonalElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ArmoryDialogDefaults.popupPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val titleText = if (progress.isActive) {
                    stringResource(R.string.downloading_progress, progress.completed, progress.total)
                } else {
                    stringResource(R.string.download_completed)
                }
                Text(
                    text = titleText,
                    style = AppTypography.bodyStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = ArmoryDialogDefaults.bodyColor,
                )
                Text(
                    text = "${progress.percent}%",
                    style = AppTypography.captionStyle,
                    fontWeight = FontWeight.Bold,
                    color = ArmoryDialogDefaults.bodyColor,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress.percent / 100f },
                color = ArmoryDialogDefaults.progressIndicatorColor,
                modifier = Modifier.fillMaxWidth(),
            )
            if (progress.failed > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.download_failed_count, progress.failed),
                    style = AppTypography.captionStyle,
                    color = ArmoryDialogDefaults.errorColor,
                )
            }
        }
    }
}
