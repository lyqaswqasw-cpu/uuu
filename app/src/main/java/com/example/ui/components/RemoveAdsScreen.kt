package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.MainViewModel
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RemoveAdsScreen(
    viewModel: MainViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isAdFree = viewModel.isAdFree
    val adFreeExpiry by viewModel.adFreeExpiry.collectAsState()

    var timeRemainingText by remember { mutableStateOf("") }
    var isLoadingAd by remember { mutableStateOf(false) }
    var showRewardVideoPlayer by remember { mutableStateOf(false) }

    // Helper to format remaining time
    fun formatRemainingTime(expiry: Long): String {
        val diff = expiry - System.currentTimeMillis()
        if (diff <= 0) return "انتهت فترة الحماية"
        val hours = (diff / (1000 * 60 * 60)).toInt()
        val mins = ((diff / (1000 * 60)) % 60).toInt()
        val secs = ((diff / 1000) % 60).toInt()
        return String.format("%02d:%02d:%02d", hours, mins, secs)
    }

    LaunchedEffect(adFreeExpiry) {
        while (true) {
            if (adFreeExpiry > System.currentTimeMillis()) {
                timeRemainingText = formatRemainingTime(adFreeExpiry)
            } else {
                timeRemainingText = "انتهت فترة الحماية من الإعلانات"
            }
            delay(1000)
        }
    }

    fun playRewardVideo() {
        if (isLoadingAd || showRewardVideoPlayer) return
        isLoadingAd = true

        val startAppAd = StartAppAd(context)
        var handled = false

        // Timeout job in case StartApp hangs or network is slow
        val timeoutJob = coroutineScope.launch {
            delay(2500)
            if (!handled) {
                handled = true
                isLoadingAd = false
                showRewardVideoPlayer = true
            }
        }

        startAppAd.setVideoListener(object : VideoListener {
            override fun onVideoCompleted() {
                viewModel.grantAdFreeHours(24)
                Toast.makeText(context, "🎉 تم تفعيل 24 ساعة بدون إعلانات بنجاح!", Toast.LENGTH_SHORT).show()
            }
        })

        startAppAd.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
            override fun onReceiveAd(ad: com.startapp.sdk.adsbase.Ad) {
                if (!handled) {
                    handled = true
                    timeoutJob.cancel()
                    isLoadingAd = false
                    startAppAd.showAd(object : AdDisplayListener {
                        override fun adHidden(ad: com.startapp.sdk.adsbase.Ad?) {
                            viewModel.grantAdFreeHours(24)
                            Toast.makeText(context, "🎉 تم تفعيل 24 ساعة بدون إعلانات بنجاح!", Toast.LENGTH_SHORT).show()
                        }
                        override fun adDisplayed(ad: com.startapp.sdk.adsbase.Ad?) {}
                        override fun adClicked(ad: com.startapp.sdk.adsbase.Ad?) {}
                        override fun adNotDisplayed(ad: com.startapp.sdk.adsbase.Ad?) {
                            // If ad failed to display, switch to internal video ad player
                            showRewardVideoPlayer = true
                        }
                    })
                }
            }

            override fun onFailedToReceiveAd(ad: com.startapp.sdk.adsbase.Ad?) {
                if (!handled) {
                    handled = true
                    timeoutJob.cancel()
                    isLoadingAd = false
                    // Start internal video ad player immediately
                    showRewardVideoPlayer = true
                }
            }
        })
    }

    // Fullscreen Video Ad Player Dialog
    if (showRewardVideoPlayer) {
        RewardVideoPlayerDialog(
            onRewardEarned = {
                viewModel.grantAdFreeHours(24)
                Toast.makeText(context, "🎉 تم تفعيل 24 ساعة بدون إعلانات بنجاح!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = {
                showRewardVideoPlayer = false
            }
        )
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                        ) {
                            Icon(Icons.Default.Close, "Close", tint = Color.White)
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = "Premium",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier
                            .size(80.dp)
                            .padding(bottom = 16.dp)
                    )

                    Text(
                        text = "تجربة بدون إعلانات",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Text(
                        text = "استمتع بمشاهدة خالية من الإعلانات! شاهد إعلان فيديو قصير واحصل على 24 ساعة كاملة من البث المستمر دون أي إعلانات.",
                        color = Color.LightGray,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    if (isAdFree) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF4CAF50).copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4CAF50)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "✨ الحماية من الإعلانات مفعّلة حالياً",
                                    color = Color(0xFF4CAF50),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "الوقت المتبقي: $timeRemainingText",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { playRewardVideo() },
                        enabled = !isLoadingAd,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAdFree) Color(0xFF4CAF50) else Color(0xFFE50914)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (isLoadingAd) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircle,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isAdFree) "تجديد لمدة 24 ساعة أخرى" else "شاهد فيديو إعلاني لتعطيل الإعلانات",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
