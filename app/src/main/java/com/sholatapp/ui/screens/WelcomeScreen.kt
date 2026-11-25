package com.sholatapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private object WelcomeMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val Gold = MubinColors.SoftGold
    val HeroTextMuted = Color(0xFFC7DBD1)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val Field = Color(0xFFF8F7F3)
    val Tile = Color(0xFFE8F0EA)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF818A85)
}

/**
 * First-run name collection. Persistence remains in MainActivity so this
 * screen only owns focus, keyboard, animation, and visual presentation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WelcomeScreen(
    onComplete: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var isVisible by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val inputBringIntoView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        delay(300)
        isVisible = true
        delay(500)
        focusRequester.requestFocus()
    }

    WelcomeScreenContent(
        name = name,
        isVisible = isVisible,
        onNameChange = { name = it },
        onSubmit = {
            if (canCompleteWelcome(name)) {
                onComplete(name.trim())
            }
        },
        inputModifier = Modifier
            .focusRequester(focusRequester)
            .bringIntoViewRequester(inputBringIntoView)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    scope.launch { inputBringIntoView.bringIntoView() }
                }
            }
    )
}

/**
 * Stateless Calm Premium Utility surface for first-run and debug preview use.
 * Focus ownership and the persistence callback remain in [WelcomeScreen].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WelcomeScreenContent(
    name: String,
    isVisible: Boolean,
    onNameChange: (String) -> Unit,
    onSubmit: () -> Unit,
    inputModifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WelcomeMubinColors.Canvas)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(scrollState),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 28.dp)
        ) {
            WelcomeHero(isVisible = isVisible)

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(800, delayMillis = 300)) +
                    slideInVertically(
                        initialOffsetY = { 28 },
                        animationSpec = tween(800, delayMillis = 300)
                    )
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    colors = CardDefaults.cardColors(containerColor = WelcomeMubinColors.Card),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, WelcomeMubinColors.CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        WelcomeIdentityTile()
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Siapa nama Anda?",
                            style = MaterialTheme.typography.titleMedium,
                            color = WelcomeMubinColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Nama Anda akan digunakan untuk salam di beranda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WelcomeMubinColors.TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = onNameChange,
                            modifier = inputModifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = "Masukkan nama Anda",
                                    color = WelcomeMubinColors.TextTertiary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = WelcomeMubinColors.Hero
                                )
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = WelcomeMubinColors.TextPrimary,
                                fontSize = 16.sp
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = WelcomeMubinColors.Hero,
                                unfocusedBorderColor = WelcomeMubinColors.CardBorder,
                                focusedContainerColor = WelcomeMubinColors.Field,
                                unfocusedContainerColor = WelcomeMubinColors.Field,
                                cursorColor = WelcomeMubinColors.Hero
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onSubmit() })
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            enabled = canCompleteWelcome(name),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WelcomeMubinColors.Hero,
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFFE5E2DA),
                                disabledContentColor = WelcomeMubinColors.TextTertiary
                            )
                        ) {
                            Text(
                                text = "Mulai",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Nama akan digunakan untuk salam di beranda.",
                            style = MaterialTheme.typography.labelSmall,
                            color = WelcomeMubinColors.TextTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHero(isVisible: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            .background(WelcomeMubinColors.Hero)
    ) {
        Image(
            painter = painterResource(R.drawable.mubin_ornament_pattern),
            contentDescription = null,
            colorFilter = ColorFilter.tint(WelcomeMubinColors.Gold),
            contentScale = ContentScale.Crop,
            alpha = 0.04f,
            modifier = Modifier.matchParentSize()
        )
        Column(
            modifier = Modifier.padding(start = 24.dp, top = 30.dp, end = 24.dp, bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                color = Color.White.copy(alpha = 0.12f),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.13f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = WelcomeMubinColors.Gold,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(800)) +
                    slideInVertically(
                        initialOffsetY = { -28 },
                        animationSpec = tween(800)
                    )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MUBIN",
                        style = MaterialTheme.typography.labelMedium,
                        color = WelcomeMubinColors.Gold,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = "Selamat datang",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Assalamualaikum Warahmatullahi Wabarakatuh",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WelcomeMubinColors.HeroTextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeIdentityTile() {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(13.dp),
        color = WelcomeMubinColors.Tile
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = WelcomeMubinColors.Hero,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

internal fun canCompleteWelcome(name: String): Boolean = name.isNotBlank()
