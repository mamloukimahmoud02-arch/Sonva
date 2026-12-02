package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.LibraryPreparationState
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.SonvaAccentPalette
import kotlin.math.sin

@Composable
fun WelcomeScreen(
  initialLanguage: AppLanguage,
  initialName: String,
  initialAccentArgb: Long,
  prepState: LibraryPreparationState,
  onLanguagePreviewChange: (AppLanguage) -> Unit,
  onAccentPreviewChange: (Long) -> Unit,
  onComplete: (name: String, language: AppLanguage, accentArgb: Long) -> Unit,
  hasMediaPermission: Boolean = false,
  onRequestPermissions: () -> Unit = {},
) {
  val strings = LocalSonvaStrings.current
  val accent = MaterialTheme.colorScheme.primary

  var selectedLang by remember { mutableStateOf(initialLanguage) }
  var userName by remember { mutableStateOf(initialName) }
  var selectedAccentArgb by remember { mutableLongStateOf(initialAccentArgb) }

  val cosmicBg = Brush.verticalGradient(
    colors = listOf(
      Color(0xFF070713),
      Color(0xFF100B26),
      Color(0xFF080714),
    )
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(cosmicBg)
      .safeDrawingPadding(),
  ) {
    // Subtle cosmic ambient glow + soundwave background
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            accent.copy(alpha = 0.20f),
            Color(0xFF6B38FB).copy(alpha = 0.08f),
            Color.Transparent,
          ),
          center = Offset(size.width * 0.25f, size.height * 0.30f),
          radius = size.maxDimension * 0.55f,
        )
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color(0xFF3E68FF).copy(alpha = 0.14f),
            Color.Transparent,
          ),
          center = Offset(size.width * 0.85f, size.height * 0.78f),
          radius = size.maxDimension * 0.45f,
        )
      )

      // Flowing harmonic curves
      val waveY = size.height * 0.46f
      for (layer in 0..2) {
        val path = Path()
        val amp = 22f + layer * 14f
        val freq = 0.011f + layer * 0.003f
        for (x in 0..size.width.toInt() step 16) {
          val xf = x.toFloat()
          val y = waveY + layer * 14f + sin(xf * freq + layer) * amp
          if (x == 0) path.moveTo(xf, y) else path.lineTo(xf, y)
        }
        drawPath(
          path = path,
          color = accent.copy(alpha = 0.12f - layer * 0.03f),
          style = Stroke(width = 2.5f, cap = StrokeCap.Round),
        )
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 680.dp

      if (isWide) {
        // Two-column desktop / tablet onboarding layout matching the reference design
        Row(modifier = Modifier.fillMaxSize()) {
          if (strings.isArabic) {
            // RTL: first child renders on the RIGHT (Setup Timeline), second on LEFT (Brand Showcase)
            WelcomeSetupTimelinePane(
              selectedLang = selectedLang,
              selectedAccentArgb = selectedAccentArgb,
              userName = userName,
              hasMediaPermission = hasMediaPermission,
              prepState = prepState,
              accent = accent,
              onSelectLanguage = {
                selectedLang = it
                onLanguagePreviewChange(it)
              },
              onSelectAccent = {
                selectedAccentArgb = it
                onAccentPreviewChange(it)
              },
              onNameChange = { userName = it },
              onRequestPermissions = onRequestPermissions,
              onContinue = { onComplete(userName, selectedLang, selectedAccentArgb) },
              modifier = Modifier
                .weight(0.62f)
                .fillMaxHeight(),
            )

            Box(
              modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.08f))
            )

            WelcomeBrandShowcasePane(
              accent = accent,
              modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            )
          } else {
            // LTR: Brand Showcase on LEFT, Setup Timeline on RIGHT
            WelcomeBrandShowcasePane(
              accent = accent,
              modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            )

            Box(
              modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.08f))
            )

            WelcomeSetupTimelinePane(
              selectedLang = selectedLang,
              selectedAccentArgb = selectedAccentArgb,
              userName = userName,
              hasMediaPermission = hasMediaPermission,
              prepState = prepState,
              accent = accent,
              onSelectLanguage = {
                selectedLang = it
                onLanguagePreviewChange(it)
              },
              onSelectAccent = {
                selectedAccentArgb = it
                onAccentPreviewChange(it)
              },
              onNameChange = { userName = it },
              onRequestPermissions = onRequestPermissions,
              onContinue = { onComplete(userName, selectedLang, selectedAccentArgb) },
              modifier = Modifier
                .weight(0.62f)
                .fillMaxHeight(),
            )
          }
        }
      } else {
        // Mobile Portrait: compact glowing brand header + full 4-step timeline + features + CTA
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          WelcomeHeroHeaderCompact(accent = accent)
          Spacer(Modifier.height(16.dp))
          WelcomeTimelineContent(
            selectedLang = selectedLang,
            selectedAccentArgb = selectedAccentArgb,
            userName = userName,
            hasMediaPermission = hasMediaPermission,
            prepState = prepState,
            accent = accent,
            onSelectLanguage = {
              selectedLang = it
              onLanguagePreviewChange(it)
            },
            onSelectAccent = {
              selectedAccentArgb = it
              onAccentPreviewChange(it)
            },
            onNameChange = { userName = it },
            onRequestPermissions = onRequestPermissions,
            onContinue = { onComplete(userName, selectedLang, selectedAccentArgb) },
          )
          Spacer(Modifier.height(16.dp))
          WelcomeFeaturesCard(accent = accent)
          Spacer(Modifier.height(14.dp))
        }
      }
    }
  }
}

@Composable
private fun WelcomeBrandShowcasePane(
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val strings = LocalSonvaStrings.current

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Spacer(Modifier.height(12.dp))

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        modifier = Modifier
          .size(108.dp)
          .shadow(28.dp, CircleShape, ambientColor = accent, spotColor = Color(0xFF7B4DFF))
          .clip(RoundedCornerShape(28.dp))
          .background(Color(0xFF171232).copy(alpha = 0.85f))
          .border(1.5.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(28.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(R.drawable.circle_logo),
          contentDescription = stringResource(R.string.cd_sonva_logo),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(82.dp)
            .clip(CircleShape),
        )
      }

      Spacer(Modifier.height(16.dp))

      Image(
        painter = painterResource(R.drawable.sonva_w),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Fit,
        modifier = Modifier.height(34.dp),
      )

      Spacer(Modifier.height(10.dp))

      Text(
        text = strings.welcomeBrandTagline,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        textAlign = TextAlign.Center,
      )
    }

    Spacer(Modifier.height(24.dp))

    WelcomeFeaturesCard(accent = accent)
  }
}

@Composable
private fun WelcomeHeroHeaderCompact(accent: Color) {
  val strings = LocalSonvaStrings.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier = Modifier
        .size(80.dp)
        .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = accent, spotColor = Color(0xFF7B4DFF))
        .clip(RoundedCornerShape(22.dp))
        .background(Color(0xFF171232).copy(alpha = 0.85f))
        .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(R.drawable.circle_logo),
        contentDescription = stringResource(R.string.cd_sonva_logo),
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(62.dp)
          .clip(CircleShape),
      )
    }
    Spacer(Modifier.height(12.dp))
    Image(
      painter = painterResource(R.drawable.sonva_w),
      contentDescription = stringResource(R.string.app_name),
      contentScale = ContentScale.Fit,
      modifier = Modifier.height(26.dp),
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = strings.welcomeBrandTagline,
      style = MaterialTheme.typography.bodySmall,
      color = Color.White.copy(alpha = 0.78f),
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun WelcomeFeaturesCard(accent: Color) {
  val strings = LocalSonvaStrings.current
  val features = listOf(
    Icons.Rounded.MusicNote to strings.welcomeFeature1,
    Icons.Rounded.Lyrics to strings.welcomeFeature2,
    Icons.Rounded.GraphicEq to strings.welcomeFeature3,
    Icons.Rounded.ContentCut to strings.welcomeFeature4,
    Icons.Rounded.FavoriteBorder to strings.welcomeFeature5,
  )

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color(0xFF120E28).copy(alpha = 0.82f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = strings.welcomeAwaitTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
      features.forEach { (icon, text) ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(19.dp),
          )
          Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.84f),
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun WelcomeSetupTimelinePane(
  selectedLang: AppLanguage,
  selectedAccentArgb: Long,
  userName: String,
  hasMediaPermission: Boolean,
  prepState: LibraryPreparationState,
  accent: Color,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectAccent: (Long) -> Unit,
  onNameChange: (String) -> Unit,
  onRequestPermissions: () -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    WelcomeTimelineContent(
      selectedLang = selectedLang,
      selectedAccentArgb = selectedAccentArgb,
      userName = userName,
      hasMediaPermission = hasMediaPermission,
      prepState = prepState,
      accent = accent,
      onSelectLanguage = onSelectLanguage,
      onSelectAccent = onSelectAccent,
      onNameChange = onNameChange,
      onRequestPermissions = onRequestPermissions,
      onContinue = onContinue,
    )
  }
}

@Composable
private fun WelcomeTimelineContent(
  selectedLang: AppLanguage,
  selectedAccentArgb: Long,
  userName: String,
  hasMediaPermission: Boolean,
  prepState: LibraryPreparationState,
  accent: Color,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectAccent: (Long) -> Unit,
  onNameChange: (String) -> Unit,
  onRequestPermissions: () -> Unit,
  onContinue: () -> Unit,
) {
  val strings = LocalSonvaStrings.current

  // Headline: "مرحباً بك في Sonva 💜"
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Text(
        text = strings.welcomeHeroHeadline,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = "Sonva",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
      )
      Spacer(Modifier.width(8.dp))
      Icon(
        imageVector = Icons.Rounded.Favorite,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(24.dp),
      )
    }

    Spacer(Modifier.height(6.dp))

    Text(
      text = strings.welcomeSetupLead,
      style = MaterialTheme.typography.titleSmall,
      color = Color.White.copy(alpha = 0.85f),
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = strings.welcomeSetupSub,
      style = MaterialTheme.typography.bodySmall,
      color = Color.White.copy(alpha = 0.65f),
      textAlign = TextAlign.Center,
    )
  }

  Spacer(Modifier.height(20.dp))

  // Step 1: Language Selection
  TimelineStepRow(
    stepNumber = 1,
    accent = accent,
    showConnector = true,
  ) {
    StepCardShell(
      title = strings.chooseLanguage,
      leadingIcon = Icons.Rounded.Language,
      accent = accent,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AppLanguage.entries.forEach { lang ->
          val isSelected = selectedLang == lang
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) accent.copy(alpha = 0.22f) else Color(0xFF1A1636).copy(alpha = 0.85f),
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) accent else Color.White.copy(alpha = 0.14f),
            ),
            onClick = { onSelectLanguage(lang) },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("welcome_lang_${lang.code}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Text(
                text = lang.displayLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
              )
              if (isSelected) {
                Spacer(Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Step 2: Accent Color Swatches
  TimelineStepRow(
    stepNumber = 2,
    accent = accent,
    showConnector = true,
  ) {
    StepCardShell(
      title = strings.choosePreferredColor,
      leadingIcon = Icons.Rounded.Palette,
      accent = accent,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SonvaAccentPalette.forEach { color ->
          val argb = color.toArgb().toLong() and 0xFFFFFFFFL
          val selected = (argb and 0xFFFFFFFFL) == (selectedAccentArgb and 0xFFFFFFFFL)
          Box(
            modifier = Modifier
              .size(48.dp)
              .clickable { onSelectAccent(argb) }
              .testTag("accent_swatch_${color.toArgb()}"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .size(if (selected) 40.dp else 34.dp)
                .then(
                  if (selected) Modifier.shadow(12.dp, CircleShape, ambientColor = color, spotColor = color)
                  else Modifier
                )
                .clip(CircleShape)
                .background(color)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                  shape = CircleShape,
                ),
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = strings.welcomeColorNote,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.62f),
      )
    }
  }

  // Step 3: User Name Input
  TimelineStepRow(
    stepNumber = 3,
    accent = accent,
    showConnector = true,
  ) {
    StepCardShell(
      title = strings.welcomeNameQuestion,
      leadingIcon = Icons.Rounded.Person,
      accent = accent,
    ) {
      OutlinedTextField(
        value = userName,
        onValueChange = onNameChange,
        singleLine = true,
        placeholder = {
          Text(
            text = strings.welcomeNamePlaceholder,
            color = Color.White.copy(alpha = 0.45f),
          )
        },
        trailingIcon = {
          Icon(
            imageVector = Icons.Rounded.SentimentSatisfiedAlt,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
          )
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = Color(0xFF191534).copy(alpha = 0.85f),
          unfocusedContainerColor = Color(0xFF191534).copy(alpha = 0.65f),
          focusedTextColor = Color.White,
          unfocusedTextColor = Color.White,
          focusedBorderColor = accent,
          unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
          cursorColor = accent,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("welcome_name_input"),
      )
    }
  }

  // Step 4: Media Permissions
  TimelineStepRow(
    stepNumber = 4,
    accent = accent,
    showConnector = false,
  ) {
    StepCardShell(
      title = strings.welcomePermTitle,
      leadingIcon = Icons.Rounded.VerifiedUser,
      accent = accent,
    ) {
      Text(
        text = strings.welcomePermBody,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.72f),
      )
      Spacer(Modifier.height(12.dp))
      Button(
        onClick = onRequestPermissions,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (hasMediaPermission) Color(0xFF1A9E74) else accent,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("welcome_grant_permission_button"),
      ) {
        Icon(
          imageVector = if (hasMediaPermission) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (hasMediaPermission) strings.welcomePermGranted else strings.grantPermission,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
      if (hasMediaPermission || prepState.audioCount > 0 || prepState.videoCount > 0) {
        Spacer(Modifier.height(8.dp))
        Text(
          text = "${prepState.audioCount} ${strings.music} • ${prepState.videoCount} ${strings.videos}",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.68f),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }

  Spacer(Modifier.height(10.dp))

  // Background scan notice banner
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = accent.copy(alpha = 0.11f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Info,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings.welcomeScanInfo1,
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = strings.welcomeScanInfo2,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.60f),
        )
      }
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
    }
  }

  Spacer(Modifier.height(14.dp))

  // Final CTA: Continue to Sonva
  Button(
    onClick = onContinue,
    shape = RoundedCornerShape(50),
    colors = ButtonDefaults.buttonColors(
      containerColor = accent,
      contentColor = Color.White,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .height(52.dp)
      .shadow(14.dp, RoundedCornerShape(50), ambientColor = accent, spotColor = accent)
      .testTag("welcome_next_button"),
  ) {
    Text(
      text = strings.welcomeContinueBtn,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.width(8.dp))
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
      contentDescription = null,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
private fun TimelineStepRow(
  stepNumber: Int,
  accent: Color,
  showConnector: Boolean,
  content: @Composable () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min),
    verticalAlignment = Alignment.Top,
  ) {
    // Timeline badge + vertical connector
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .width(34.dp)
        .fillMaxHeight(),
    ) {
      Spacer(Modifier.height(14.dp))
      Box(
        modifier = Modifier
          .size(28.dp)
          .shadow(8.dp, CircleShape, ambientColor = accent, spotColor = accent)
          .clip(CircleShape)
          .background(accent),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stepNumber.toString(),
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        )
      }
      if (showConnector) {
        Box(
          modifier = Modifier
            .width(2.dp)
            .weight(1f)
            .padding(top = 4.dp)
            .background(accent.copy(alpha = 0.35f)),
        )
      }
    }

    Spacer(Modifier.width(10.dp))

    Box(
      modifier = Modifier
        .weight(1f)
        .padding(bottom = 14.dp),
    ) {
      content()
    }
  }
}

@Composable
private fun StepCardShell(
  title: String,
  leadingIcon: ImageVector,
  accent: Color,
  body: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = Color(0xFF130F2A).copy(alpha = 0.80f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = accent.copy(alpha = 0.9f),
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(Modifier.height(12.dp))
      body()
    }
  }
}
