package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.LibraryPreparationState
import com.example.ui.components.GlassCard
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.theme.SonvaAccentPalette

@Composable
fun WelcomeScreen(
  initialLanguage: AppLanguage,
  initialName: String,
  initialAccentArgb: Long,
  prepState: LibraryPreparationState,
  onLanguagePreviewChange: (AppLanguage) -> Unit,
  onAccentPreviewChange: (Long) -> Unit,
  onComplete: (name: String, language: AppLanguage, accentArgb: Long) -> Unit,
) {
  val glass = LocalSonvaGlass.current
  val strings = LocalSonvaStrings.current
  val accent = MaterialTheme.colorScheme.primary

  var step by remember { mutableIntStateOf(0) }
  var selectedLang by remember { mutableStateOf(initialLanguage) }
  var userName by remember { mutableStateOf(initialName) }
  var selectedAccentArgb by remember { mutableLongStateOf(initialAccentArgb) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .safeDrawingPadding()
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(R.drawable.circle_logo),
        contentDescription = stringResource(R.string.cd_sonva_logo),
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(74.dp)
          .clip(CircleShape)
          .border(2.dp, accent, CircleShape),
      )

      Spacer(Modifier.height(14.dp))

      Text(
        text = strings.welcomeTitle,
        style = MaterialTheme.typography.headlineMedium,
        color = glass.textPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = strings.welcomeSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = glass.textSecondary,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(18.dp))

      // Step indicators
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (i in 0..2) {
          Box(
            modifier = Modifier
              .height(6.dp)
              .width(if (i == step) 34.dp else 14.dp)
              .clip(RoundedCornerShape(50))
              .background(if (i <= step) accent else glass.cardBorder),
          )
        }
      }

      Spacer(Modifier.height(20.dp))

      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "${strings.stepOf} ${step + 1} / 3",
            style = MaterialTheme.typography.labelLarge,
            color = accent,
          )
          Spacer(Modifier.height(10.dp))

          when (step) {
            0 -> {
              Text(
                text = strings.chooseLanguage,
                style = MaterialTheme.typography.titleLarge,
                color = glass.textPrimary,
              )
              Spacer(Modifier.height(14.dp))
              AppLanguage.entries.forEach { lang ->
                val isSelected = selectedLang == lang
                GlassCard(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .testTag("welcome_lang_${lang.code}"),
                  fillColor = if (isSelected) accent.copy(alpha = 0.22f) else glass.pillFill,
                  borderColor = if (isSelected) accent else glass.cardBorder,
                  onClick = {
                    selectedLang = lang
                    onLanguagePreviewChange(lang)
                  },
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = lang.displayLabel,
                      style = MaterialTheme.typography.titleMedium,
                      color = glass.textPrimary,
                    )
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = accent,
                      )
                    }
                  }
                }
              }
            }

            1 -> {
              Text(
                text = strings.yourNameLabel,
                style = MaterialTheme.typography.titleLarge,
                color = glass.textPrimary,
              )
              Spacer(Modifier.height(12.dp))
              OutlinedTextField(
                value = userName,
                onValueChange = { userName = it },
                singleLine = true,
                placeholder = { Text(strings.yourNameHint, color = glass.textMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                  focusedTextColor = glass.textPrimary,
                  unfocusedTextColor = glass.textPrimary,
                  focusedBorderColor = accent,
                  unfocusedBorderColor = glass.cardBorder,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("welcome_name_input"),
              )
              Spacer(Modifier.height(12.dp))
              Text(
                text = "${prepState.audioCount} ${strings.music} • ${prepState.videoCount} ${strings.videos}",
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary,
              )
            }

            else -> {
              Text(
                text = strings.chooseAccent,
                style = MaterialTheme.typography.titleLarge,
                color = glass.textPrimary,
              )
              Spacer(Modifier.height(16.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                SonvaAccentPalette.take(4).forEach { color ->
                  AccentSwatch(
                    color = color,
                    selected = color.toArgb().toLong() and 0xFFFFFFFFL == selectedAccentArgb and 0xFFFFFFFFL,
                    onClick = {
                      val argb = color.toArgb().toLong() and 0xFFFFFFFFL
                      selectedAccentArgb = argb
                      onAccentPreviewChange(argb)
                    },
                  )
                }
              }
              Spacer(Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                SonvaAccentPalette.drop(4).forEach { color ->
                  AccentSwatch(
                    color = color,
                    selected = color.toArgb().toLong() and 0xFFFFFFFFL == selectedAccentArgb and 0xFFFFFFFFL,
                    onClick = {
                      val argb = color.toArgb().toLong() and 0xFFFFFFFFL
                      selectedAccentArgb = argb
                      onAccentPreviewChange(argb)
                    },
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(22.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (step > 0) {
              OutlinedButton(
                onClick = { step-- },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("welcome_back_button"),
              ) {
                Text(stringResource(R.string.cd_back), color = glass.textPrimary)
              }
            }
            Button(
              onClick = {
                if (step < 2) {
                  step++
                } else {
                  onComplete(userName, selectedLang, selectedAccentArgb)
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = accent),
              modifier = Modifier
                .weight(1.4f)
                .height(48.dp)
                .testTag("welcome_next_button"),
            ) {
              Text(
                text = if (step < 2) strings.continueBtn else strings.startListening,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AccentSwatch(
  color: Color,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(50.dp)
      .clip(CircleShape)
      .background(color)
      .border(
        width = if (selected) 3.dp else 1.dp,
        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
        shape = CircleShape,
      )
      .clickable(onClick = onClick)
      .testTag("accent_swatch_${color.toArgb()}"),
    contentAlignment = Alignment.Center,
  ) {
    if (selected) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
        tint = Color.Black,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}
