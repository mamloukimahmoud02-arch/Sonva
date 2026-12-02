package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LibraryPreparationState
import com.example.ui.components.GlassCard
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SplashScreen(
  hasMediaPermission: Boolean,
  welcomeShown: Boolean,
  prepState: LibraryPreparationState,
  onPermissionResult: () -> Unit,
  onNavigateNext: (goToWelcome: Boolean) -> Unit,
) {
  val glass = LocalSonvaGlass.current
  val strings = LocalSonvaStrings.current
  val accent = MaterialTheme.colorScheme.primary
  var permissionRequestedOnce by remember { mutableStateOf(false) }
  var navigated by remember { mutableStateOf(false) }

  val requiredPermissions = remember {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.POST_NOTIFICATIONS,
      )
    } else {
      arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
  }

  val permLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) {
    permissionRequestedOnce = true
    onPermissionResult()
  }

  LaunchedEffect(Unit) {
    if (!hasMediaPermission && !permissionRequestedOnce) {
      delay(350L)
      permLauncher.launch(requiredPermissions)
    }
  }

  LaunchedEffect(hasMediaPermission, permissionRequestedOnce, prepState.isPreparing) {
    if (!navigated && (hasMediaPermission || permissionRequestedOnce)) {
      delay(if (hasMediaPermission) 1150L else 900L)
      if (!navigated) {
        navigated = true
        onNavigateNext(!welcomeShown)
      }
    }
  }

  val infinite = rememberInfiniteTransition(label = "splash_anim")
  val wavePhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(2200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "wave",
  )

  val stars = remember {
    listOf(
      Offset(0.89f, 0.12f) to 3.5f,
      Offset(0.78f, 0.22f) to 4.5f,
      Offset(0.04f, 0.35f) to 3.0f,
      Offset(0.74f, 0.36f) to 4.2f,
      Offset(0.06f, 0.40f) to 2.4f,
      Offset(0.21f, 0.58f) to 4.0f,
      Offset(0.15f, 0.61f) to 2.6f,
      Offset(0.12f, 0.62f) to 3.2f,
      Offset(0.59f, 0.60f) to 3.4f,
      Offset(0.88f, 0.60f) to 3.0f,
      Offset(0.17f, 0.68f) to 4.0f,
      Offset(0.66f, 0.88f) to 4.2f,
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF05060A)),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Subtle top-right violet & bottom-left cyan radial ambiance
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF28113A).copy(alpha = 0.45f), Color.Transparent),
          center = Offset(size.width * 0.92f, size.height * 0.08f),
          radius = size.minDimension * 0.65f,
        ),
        center = Offset(size.width * 0.92f, size.height * 0.08f),
        radius = size.minDimension * 0.65f,
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF0A2438).copy(alpha = 0.40f), Color.Transparent),
          center = Offset(size.width * 0.10f, size.height * 0.92f),
          radius = size.minDimension * 0.65f,
        ),
        center = Offset(size.width * 0.10f, size.height * 0.92f),
        radius = size.minDimension * 0.65f,
      )

      stars.forEach { (norm, r) ->
        drawCircle(
          color = Color.White.copy(alpha = 0.42f),
          radius = r,
          center = Offset(norm.x * size.width, norm.y * size.height),
        )
      }
    }

    // Center branding stack matching original screenshot
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .align(Alignment.Center)
        .padding(horizontal = 24.dp)
        .widthIn(max = 420.dp),
    ) {
      Image(
        painter = painterResource(R.drawable.circle_logo),
        contentDescription = stringResource(R.string.cd_sonva_logo),
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(118.dp)
          .clip(CircleShape),
      )

      Spacer(Modifier.height(22.dp))

      Image(
        painter = painterResource(R.drawable.sonva_w),
        contentDescription = strings.appName,
        modifier = Modifier.height(36.dp),
        contentScale = ContentScale.Fit,
      )

      Spacer(Modifier.height(18.dp))

      Text(
        text = strings.splashTagline,
        style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.6.sp),
        color = Color.White.copy(alpha = 0.92f),
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
      )

      if (!hasMediaPermission && permissionRequestedOnce) {
        Spacer(Modifier.height(26.dp))
        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = strings.permissionNeededTitle,
              style = MaterialTheme.typography.titleMedium,
              color = glass.textPrimary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = strings.permissionNeededBody,
              style = MaterialTheme.typography.bodySmall,
              color = glass.textSecondary,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Button(
              onClick = { permLauncher.launch(requiredPermissions) },
              colors = ButtonDefaults.buttonColors(containerColor = accent),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("splash_grant_permission_button"),
            ) {
              Text(strings.grantPermission, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // Bottom magenta equalizer + preparing text + copyright
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = 26.dp),
    ) {
      Canvas(modifier = Modifier.size(width = 96.dp, height = 34.dp)) {
        val bars = 5
        val step = size.width / bars
        val barColor = Color(0xFFFF3E7F)
        for (i in 0 until bars) {
          val phase = ((wavePhase + i * 54f) * PI / 180.0)
          val hFrac = (0.32f + 0.68f * ((sin(phase).toFloat() + 1f) / 2f)).coerceIn(0.28f, 1f)
          val x = i * step + step / 2f
          val barH = size.height * hFrac
          drawLine(
            color = barColor,
            start = Offset(x, (size.height - barH) / 2f),
            end = Offset(x, (size.height + barH) / 2f),
            strokeWidth = 9f,
            cap = StrokeCap.Round,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      Text(
        text = strings.splashPreparing,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.56f),
      )

      Spacer(Modifier.height(18.dp))

      Text(
        text = "© 2026 SONVA",
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
        color = Color.White.copy(alpha = 0.34f),
      )
    }
  }
}
