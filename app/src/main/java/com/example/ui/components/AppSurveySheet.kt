package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.APP_SURVEY_OPTIONS
import com.example.ui.theme.SmileTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSurveySheet(
    onSubmit: (rating: String, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val isNight = SmileTheme.colors.isNight
    val bg = if (isNight) Color(0xFF141417) else Color.White
    val pill = if (isNight) Color(0xFF222226) else Color(0xFFF3F3F5)
    val ink = if (isNight) Color.White else Color(0xFF0F0F12)
    val muted = if (isNight) Color(0xFF9E9EA6) else Color(0xFF6B6B73)
    val divider = if (isNight) Color(0xFF2A2A2F) else Color(0xFFE6E6EA)
    val accentBg = if (isNight) Color.White else Color(0xFF0F0F12)
    val accentFg = if (isNight) Color(0xFF0F0F12) else Color.White

    var selectedOption by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = bg,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .testTag("app_survey_sheet"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, divider),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(34.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.smilesleep_logo),
                        contentDescription = "Smilesleep",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .padding(2.dp)
                            .clip(CircleShape),
                    )
                }
                Text(
                    text = "How well is Smilesleep working for you?",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                    ),
                    color = ink,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("app_survey_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close survey",
                        tint = muted,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            APP_SURVEY_OPTIONS.forEach { option ->
                val isSelected = selectedOption == option
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) pill else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, ink.copy(alpha = 0.4f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedOption = option }
                        .testTag("survey_option_${option.lowercase().replace(" ", "_")}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = ink,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) ink else muted.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            HorizontalDivider(
                color = divider,
                modifier = Modifier.padding(vertical = 6.dp),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(400) },
                label = { Text("Optional note") },
                placeholder = { Text("Tell us what we can improve...") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ink,
                    unfocusedBorderColor = divider,
                    focusedLabelColor = ink,
                    unfocusedLabelColor = muted,
                    focusedTextColor = ink,
                    unfocusedTextColor = ink,
                    cursorColor = ink,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_survey_note_input"),
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = {
                        if (selectedOption.isNotBlank()) {
                            onSubmit(selectedOption, note.trim())
                        }
                    },
                    enabled = selectedOption.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentBg,
                        contentColor = accentFg,
                        disabledContainerColor = pill,
                        disabledContentColor = muted,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("app_survey_submit_btn"),
                ) {
                    Text(
                        text = "Submit Feedback",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
