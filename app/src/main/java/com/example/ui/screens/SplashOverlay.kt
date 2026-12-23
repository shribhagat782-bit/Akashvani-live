package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.NeonBackdrop
import com.example.ui.components.NeonCircularPlayerHero
import com.example.ui.components.NeonWaveformLogo
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.TextPureWhite

@Composable
fun SplashOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeonBackdrop(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            NeonCircularPlayerHero(
                isPlaying = true,
                isConnecting = false
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "AKASHVANI LIVE",
                style = MaterialTheme.typography.displaySmall.copy(
                    color = TextPureWhite,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.tagline_subtitle),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = NeonCyanBlue,
                    letterSpacing = 2.4.sp
                )
            )
            Spacer(modifier = Modifier.height(24.dp))
            NeonWaveformLogo(isAnimating = true, height = 30.dp)
        }
    }
}
