package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass

@Composable
fun PermissionsOnboardingSheet(
    hasMicPermission: Boolean,
    hasNotifPermission: Boolean,
    hasOverlayPermission: Boolean,
    isBatteryIgnored: Boolean,
    onRequestMicAndNotif: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestBattery: () -> Unit,
    onGrantAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val isAr = LocalAppStrings.current.language == AppLanguage.ARABIC
    val needsNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val effectiveNotifGranted = !needsNotif || hasNotifPermission

    val totalCount = if (needsNotif) 4 else 3
    val grantedCount = (if (hasMicPermission) 1 else 0) +
        (if (needsNotif && hasNotifPermission) 1 else 0) +
        (if (hasOverlayPermission) 1 else 0) +
        (if (isBatteryIgnored) 1 else 0)
    val allGranted = grantedCount >= totalCount

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                cornerRadius = 28.dp,
                accentTint = glass.accentPrimary,
                contentPadding = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        glass.accentPrimary.copy(alpha = 0.24f),
                                        glass.accentSecondary.copy(alpha = 0.14f)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = glass.accentSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = if (isAr) "تجهيز صلاحيات التطبيق" else "Set Up App Permissions",
                        color = glass.primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = if (isAr) {
                            "امنح هذه الصلاحيات مرة واحدة ليعمل التسجيل والصوت والزر العائم بكامل كفاءة التطبيق دون انقطاع."
                        } else {
                            "Grant these permissions once so screen recording, audio, and floating controls work smoothly without interruption."
                        },
                        color = glass.secondaryText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )

                    LiquidGlassPill(
                        selected = allGranted,
                        accentColor = if (allGranted) LiquidGlassPalette.AccentMint else glass.accentPrimary,
                        modifier = Modifier.height(30.dp)
                    ) {
                        BidiLtrText(
                            text = if (isAr) "$grantedCount / $totalCount مفعّلة" else "$grantedCount / $totalCount Granted",
                            color = if (allGranted) LiquidGlassPalette.AccentMint else glass.accentSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PermissionStatusRow(
                            icon = Icons.Rounded.Mic,
                            title = if (isAr) "الميكروفون" else "Microphone",
                            subtitle = if (isAr) "لتسجيل صوتك مع فيديو الشاشة" else "Record your voice alongside screen video",
                            granted = hasMicPermission,
                            isAr = isAr,
                            testTag = "permissions_row_mic",
                            onClick = onRequestMicAndNotif
                        )

                        if (needsNotif) {
                            PermissionStatusRow(
                                icon = Icons.Rounded.NotificationsActive,
                                title = if (isAr) "الإشعارات" else "Notifications",
                                subtitle = if (isAr) "لإظهار أزرار الإيقاف والاستمرار أثناء التسجيل" else "Show recording controls in the notification bar",
                                granted = effectiveNotifGranted,
                                isAr = isAr,
                                testTag = "permissions_row_notif",
                                onClick = onRequestMicAndNotif
                            )
                        }

                        PermissionStatusRow(
                            icon = Icons.Rounded.Layers,
                            title = if (isAr) "الظهور فوق التطبيقات" else "Display Over Other Apps",
                            subtitle = if (isAr) "للمؤشر والزر العائم وأداة الرسم أثناء التصوير" else "For floating controls, cursor, and fade-out ink",
                            granted = hasOverlayPermission,
                            isAr = isAr,
                            testTag = "permissions_row_overlay",
                            onClick = onRequestOverlay
                        )

                        PermissionStatusRow(
                            icon = Icons.Rounded.BatteryChargingFull,
                            title = if (isAr) "استثناء تحسين البطارية" else "Ignore Battery Optimization",
                            subtitle = if (isAr) "لمنع النظام من إيقاف التسجيل عند قفل الشاشة" else "Prevent system from stopping recording in background",
                            granted = isBatteryIgnored,
                            isAr = isAr,
                            testTag = "permissions_row_battery",
                            onClick = onRequestBattery
                        )
                    }

                    Text(
                        text = if (isAr) {
                            "ملاحظة: إذن التقاط الشاشة يطلبه نظام أندرويد تلقائياً عند الضغط على زر التسجيل في كل مرة لحماية خصوصيتك."
                        } else {
                            "Note: Android requests screen capture permission each time you start recording to protect your privacy."
                        },
                        color = glass.secondaryText.copy(alpha = 0.85f),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    if (allGranted) {
                        CyanTealCtaButton(
                            onClick = onDismiss,
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("permissions_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LiquidGlassPalette.DarkOnCta,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "تم، ابدأ الاستخدام" else "Done, Start Using",
                                color = LiquidGlassPalette.DarkOnCta,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    } else {
                        CyanTealCtaButton(
                            onClick = onGrantAll,
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("permissions_grant_all_button")
                        ) {
                            Text(
                                text = if (isAr) "منح جميع الصلاحيات" else "Grant All Permissions",
                                color = LiquidGlassPalette.DarkOnCta,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("permissions_dismiss_button")
                        ) {
                            Text(
                                text = if (isAr) "لاحقاً" else "Later",
                                color = glass.secondaryText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    isAr: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(18.dp)
    val accent = if (granted) LiquidGlassPalette.AccentMint else glass.accentPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(
                if (granted) LiquidGlassPalette.AccentMint.copy(alpha = 0.08f)
                else Color.White.copy(alpha = 0.05f)
            )
            .border(
                1.dp,
                if (granted) LiquidGlassPalette.AccentMint.copy(alpha = 0.42f)
                else Color.White.copy(alpha = 0.14f),
                shape
            )
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassIconBadge(icon = icon, tint = accent, size = 38.dp)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = glass.primaryText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = glass.secondaryText,
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
        }

        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = if (isAr) "تم المنح" else "Granted",
                tint = LiquidGlassPalette.AccentMint,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = if (isAr) "منح الإذن" else "Grant",
                tint = glass.accentSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
