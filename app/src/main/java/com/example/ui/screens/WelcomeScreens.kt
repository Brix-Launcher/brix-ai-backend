package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.launch

@Composable
fun BrixLogo(modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.22f))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.47f)
                .rotate(45f)
                .background(Color.Black)
        )
    }
}

@Composable
fun SplashScreen() {
    var animateStart by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (animateStart) 1f else 0.7f,
        animationSpec = tween(1500, easing = EaseOutExpo),
        label = "LogoScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (animateStart) 1f else 0f,
        animationSpec = tween(1200, easing = LinearEasing),
        label = "LogoAlpha"
    )

    LaunchedEffect(Unit) {
        animateStart = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            BrixLogo(
                size = 80.dp,
                modifier = Modifier
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        alpha = alpha
                    )
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Brix AI",
                color = PrimaryText,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 1.5.sp,
                modifier = Modifier.graphicsLayer(alpha = alpha)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "by Finix Studios",
                color = MutedText,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.graphicsLayer(alpha = alpha)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Skip Button (except on last page)
        if (pagerState.currentPage < 2) {
            TextButton(
                onClick = onFinished,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .testTag("onboarding_skip_button")
            ) {
                Text("Skip", color = SecondaryText, fontSize = 14.sp)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 32.dp, end = 32.dp, top = 32.dp, bottom = 124.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Visual Representation
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when (page) {
                        0 -> OnboardingVisualPage1()
                        1 -> OnboardingVisualPage2()
                        2 -> OnboardingVisualPage3()
                    }
                }

                // Title & Content
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (page) {
                            0 -> "Meet Brix AI"
                            1 -> "Ask Anything"
                            else -> "Made for You"
                        },
                        color = PrimaryText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (page == 0) {
                        Text(
                            text = "Your intelligent assistant for learning, writing, coding and everyday questions.",
                            color = SecondaryText,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                    } else {
                        // Bullets
                        val bullets = if (page == 1) {
                            listOf(
                                "Chat naturally in multiple languages",
                                "Get instant, clean coding assistance",
                                "Upload documents & extract insights",
                                "Analyse images & sketch outlines",
                                "Seamless multi-turn conversation memory"
                            )
                        } else {
                            listOf(
                                "Fluent in English, Hindi & Hinglish",
                                "Context-aware & personalized replies",
                                "Bespoke personality selection",
                                "Completely secure & offline-first storage"
                            )
                        }
                        
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            bullets.forEach { text ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = PrimaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = text,
                                        color = SecondaryText,
                                        fontSize = 14.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
        }

        // Bottom Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Page Indicator Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                repeat(3) { index ->
                    val isActive = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (isActive) 12.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (isActive) PrimaryButton else MutedText)
                    )
                }
            }

            // Next / Finish Button
            if (pagerState.currentPage < 2) {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryButton, contentColor = PrimaryButtonText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Continue", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            } else {
                Button(
                    onClick = onFinished,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryButton, contentColor = PrimaryButtonText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("onboarding_finish_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Start Using Brix AI", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Developed by Finix Studios",
                color = MutedText,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun OnboardingVisualPage1() {
    val infiniteTransition = rememberInfiniteTransition(label = "Visual1")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(animation = tween(1500, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse),
        label = "Pulse"
    )
    BrixLogo(size = 110.dp, modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale))
}

@Composable
fun OnboardingVisualPage2() {
    val infiniteTransition = rememberInfiniteTransition(label = "Visual2")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = -12f,
        animationSpec = infiniteRepeatable(animation = tween(2000, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse),
        label = "Float"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .graphicsLayer(translationY = offsetY)
            .clip(RoundedCornerShape(16.dp))
            .background(SecondaryBackground)
            .border(1.dp, BrixBorderColor, RoundedCornerShape(16.dp))
            .padding(24.dp)
            .size(160.dp, 120.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryText))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.height(4.dp).weight(1f).background(MutedText, RoundedCornerShape(2.dp)))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BrixBorderColor))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Code, contentDescription = null, tint = PrimaryText, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.height(4.dp).weight(1f).background(SecondaryText, RoundedCornerShape(2.dp)))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.AttachFile, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.height(4.dp).weight(0.6f).background(MutedText, RoundedCornerShape(2.dp)))
        }
    }
}

@Composable
fun OnboardingVisualPage3() {
    val infiniteTransition = rememberInfiniteTransition(label = "Visual3")
    val rotateAngle by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(8000, easing = LinearEasing)),
        label = "Rotate"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(160.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Language,
            contentDescription = null,
            tint = PrimaryText.copy(alpha = 0.8f),
            modifier = Modifier
                .size(100.dp)
                .rotate(rotateAngle)
        )
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(MainBackground)
                .border(2.dp, PrimaryButton, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = PrimaryText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun GuestChoiceScreen(viewModel: ChatViewModel) {
    var isSignUpMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BrixLogo(size = 72.dp)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Secure AI Workspace",
                color = PrimaryText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Experience the speed of offline-first intelligence.",
                color = SecondaryText,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))

            if (isSignUpMode) {
                // Register / Sign In Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SecondaryBackground)
                        .border(1.dp, BrixBorderColor, RoundedCornerShape(12.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Create Pro Account",
                        color = PrimaryText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name", color = MutedText) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PrimaryText,
                            unfocusedTextColor = PrimaryText,
                            focusedBorderColor = PrimaryText,
                            unfocusedBorderColor = BrixBorderColor
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address", color = MutedText) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PrimaryText,
                            unfocusedTextColor = PrimaryText,
                            focusedBorderColor = PrimaryText,
                            unfocusedBorderColor = BrixBorderColor
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                    )

                    Button(
                        onClick = {
                            if (name.isNotBlank() && email.isNotBlank()) {
                                viewModel.completeGuestChoice(asGuest = false, name = name, email = email)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryButton, contentColor = PrimaryButtonText),
                        shape = RoundedCornerShape(8.dp),
                        enabled = name.isNotBlank() && email.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_submit_button")
                    ) {
                        Text("Register & Enter", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    TextButton(
                        onClick = { isSignUpMode = false },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Back to Selection", color = PrimaryText, fontSize = 13.sp)
                    }
                }
            } else {
                // Main Choice Cards
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Option 1: Guest Mode
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SecondaryBackground)
                            .border(1.dp, BrixBorderColor, RoundedCornerShape(12.dp))
                            .clickable { viewModel.completeGuestChoice(asGuest = true) }
                            .padding(20.dp)
                            .testTag("guest_mode_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Continue as Guest",
                                color = PrimaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = PrimaryText)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Explore Brix AI immediately. No account or internet required. Ideal for quick locally persistent chats.",
                            color = SecondaryText,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }

                    // Option 2: Register Account
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SecondaryBackground)
                            .border(1.dp, BrixBorderColor, RoundedCornerShape(12.dp))
                            .clickable { isSignUpMode = true }
                            .padding(20.dp)
                            .testTag("pro_account_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Register Pro Account",
                                color = PrimaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = PrimaryText)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Set up your personalized display name and email. Unlocks advanced features, custom memories and full model routing configuration.",
                            color = SecondaryText,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}
