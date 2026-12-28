package com.northfield.brinevault.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.brinevault.R
import com.northfield.brinevault.domain.AiCheckMode
import com.northfield.brinevault.ui.ActiveModal
import com.northfield.brinevault.ui.AiCheckUiState
import com.northfield.brinevault.ui.BrineUiEvent

@Composable
fun AiCheckScreen(
    aiState: AiCheckUiState,
    isProActive: Boolean,
    onEvent: (BrineUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onEvent(BrineUiEvent.AnalyzePhotoUri(uri))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.ai_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.ai_subtitle),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.ai_disclaimer),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.padding(12.dp),
            )
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val modes = listOf(
                AiCheckMode.SURFACE_FILM to (R.string.ai_mode_surface to "ai_mode_surface"),
                AiCheckMode.PH_STRIP to (R.string.ai_mode_ph to "ai_mode_ph"),
            )
            modes.forEachIndexed { idx, (mode, labelInfo) ->
                SegmentedButton(
                    selected = aiState.mode == mode,
                    onClick = { onEvent(BrineUiEvent.SetAiMode(mode)) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                    modifier = Modifier.testTag(labelInfo.second),
                ) {
                    Text(text = stringResource(labelInfo.first), maxLines = 1)
                }
            }
        }

        OutlinedTextField(
            value = aiState.fermentLabel,
            onValueChange = { onEvent(BrineUiEvent.SetAiFermentLabel(it)) },
            label = { Text(stringResource(R.string.new_jar_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (!isProActive) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ai_pro_locked_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.ai_pro_locked_body),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                    Button(
                        onClick = { onEvent(BrineUiEvent.OpenModal(ActiveModal.PAYWALL)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_unlock_pro_btn"),
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.ai_unlock_cta))
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_pick_photo_btn"),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ai_pick_photo))
                }

                FilledTonalButton(
                    onClick = { onEvent(BrineUiEvent.RunSampleAiCheck) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_sample_btn"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ai_run_sample))
                }
            }
        }

        aiState.selectedPreviewBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp)),
            )
        }

        if (aiState.isAnalyzing) {
            CircularProgressIndicator()
        }

        aiState.result?.let { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_result_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = res.title, style = MaterialTheme.typography.titleMedium)
                    Text(text = res.summary, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = res.guidance,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
