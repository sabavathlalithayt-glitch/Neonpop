package com.example.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PowerUpType
import com.example.model.BUBBLE_SKINS
import com.example.model.BubbleSkin
import com.example.model.COIN_PACKS
import com.example.model.CoinOrder
import com.example.model.CoinPack
import com.example.model.GameConstants
import com.example.model.UserProfile
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianStroke
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class ShopTab(val label: String) {
    POWER_UPS("POWER-UPS"),
    SKINS("SKINS"),
    COINS("COIN PACKS")
}

@Composable
fun ShopScreen(
    profile: UserProfile,
    coinOrders: List<CoinOrder>,
    onBack: () -> Unit,
    onWatchAds: () -> Unit,
    onBuyPowerUp: (PowerUpType) -> Unit,
    onBuyOrEquipSkin: (BubbleSkin) -> Unit,
    onSubmitCoinOrder: (CoinPack, String, () -> Unit) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(ShopTab.POWER_UPS) }
    var selectedPack by remember { mutableStateOf<CoinPack?>(null) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_shop_banner_1798098272251)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianVoid, Color(0xFF0E1025), ObsidianVoid))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianElevated)
                            .testTag("shop_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Levels",
                            tint = NeonCyan
                        )
                    }
                    Text(
                        text = "SHOP",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WatchAdsChip(label = "+20", onClick = onWatchAds)
                    CoinBalanceChip(coins = profile.coins)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Shop Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.2f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianSurface)
            ) {
                AsyncImage(
                    model = R.drawable.img_shop_banner_1798098272251,
                    contentDescription = "NeonPop Shop banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianVoid.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = "GEAR UP",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Fireballs • Bombs • Skins • Coins",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ShopTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) NeonPink else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("shop_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) TextPrimary else TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (selectedTab) {
                    ShopTab.POWER_UPS -> {
                        item {
                            PowerUpCard(
                                title = "Fireball",
                                subtitle = "Burns straight through every bubble along its path to the top.",
                                priceCoins = GameConstants.FIREBALL_COST,
                                ownedCount = profile.fireballsOwned.toInt(),
                                accentColor = NeonOrange,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = "Fireball",
                                        tint = NeonOrange,
                                        modifier = Modifier.size(34.dp)
                                    )
                                },
                                canAfford = profile.coins >= GameConstants.FIREBALL_COST,
                                onBuy = { onBuyPowerUp(PowerUpType.FIREBALL) },
                                tag = "buy_fireball_button"
                            )
                        }
                        item {
                            PowerUpCard(
                                title = "Bomb",
                                subtitle = "Blasts a massive radius on impact and drops floating clusters below.",
                                priceCoins = GameConstants.BOMB_COST,
                                ownedCount = profile.bombsOwned.toInt(),
                                accentColor = NeonPink,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Whatshot,
                                        contentDescription = "Bomb",
                                        tint = NeonPink,
                                        modifier = Modifier.size(34.dp)
                                    )
                                },
                                canAfford = profile.coins >= GameConstants.BOMB_COST,
                                onBuy = { onBuyPowerUp(PowerUpType.BOMB) },
                                tag = "buy_bomb_button"
                            )
                        }
                    }

                    ShopTab.SKINS -> {
                        items(BUBBLE_SKINS, key = { it.id }) { skin ->
                            val owned = profile.unlockedSkins.contains(skin.id)
                            val equipped = profile.equippedSkinId == skin.id
                            SkinShopCard(
                                skin = skin,
                                owned = owned,
                                equipped = equipped,
                                canAfford = profile.coins >= skin.priceCoins,
                                onAction = { onBuyOrEquipSkin(skin) }
                            )
                        }
                    }

                    ShopTab.COINS -> {
                        item {
                            UpiInfoBanner(
                                onCopy = {
                                    copyToClipboard(context, GameConstants.UPI_PAYEE_ID)
                                    onMessage("UPI ID copied: ${GameConstants.UPI_PAYEE_ID}")
                                }
                            )
                        }
                        items(COIN_PACKS, key = { it.id }) { pack ->
                            CoinPackCard(
                                pack = pack,
                                onBuy = { selectedPack = pack }
                            )
                        }
                        if (coinOrders.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "RECENT UPI ORDERS",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NeonCyan
                                )
                            }
                            items(coinOrders, key = { it.id.ifEmpty { it.utrReference } }) { order ->
                                OrderHistoryCard(order = order)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPack?.let { pack ->
        UpiPaymentSheet(
            pack = pack,
            onCopyUpi = {
                copyToClipboard(context, GameConstants.UPI_PAYEE_ID)
                onMessage("UPI ID copied: ${GameConstants.UPI_PAYEE_ID}")
            },
            onOpenUpiApp = {
                launchUpiIntent(context, pack, onMessage)
            },
            onSubmitOrder = { utr ->
                onSubmitCoinOrder(pack, utr) {
                    selectedPack = null
                }
            },
            onDismiss = { selectedPack = null }
        )
    }
}

@Composable
private fun PowerUpCard(
    title: String,
    subtitle: String,
    priceCoins: Int,
    ownedCount: Int,
    accentColor: Color,
    icon: @Composable () -> Unit,
    canAfford: Boolean,
    onBuy: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianSurface
                    ) {
                        Text(
                            text = "OWNED $ownedCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onBuy,
                    enabled = canAfford,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = ObsidianStroke,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(tag)
                ) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("BUY • $priceCoins COINS", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SkinShopCard(
    skin: BubbleSkin,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianElevated.copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (equipped) 2.dp else 1.dp,
            color = when {
                equipped -> NeonCyan
                owned -> NeonLime.copy(alpha = 0.5f)
                else -> ObsidianStroke
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkinPreviewCluster(
                skinStyle = skin.style,
                modifier = Modifier
                    .width(104.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianVoid)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(skin.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(skin.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Button(
                onClick = onAction,
                enabled = equipped || owned || canAfford,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        equipped -> NeonCyan.copy(alpha = 0.25f)
                        owned -> NeonLime
                        else -> NeonPink
                    },
                    contentColor = if (owned && !equipped) ObsidianVoid else TextPrimary
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("skin_button_${skin.id}")
            ) {
                when {
                    equipped -> {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("USING", style = MaterialTheme.typography.labelMedium)
                    }
                    owned -> Text("EQUIP", style = MaterialTheme.typography.labelMedium)
                    else -> Text("${skin.priceCoins}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun UpiInfoBanner(onCopy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Pay via UPI ID", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                Text(GameConstants.UPI_PAYEE_ID, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("Scanner coming soon • Orders record as Pending", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("copy_upi_id_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UPI ID", tint = NeonPink)
            }
        }
    }
}

@Composable
private fun CoinPackCard(pack: CoinPack, onBuy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianElevated.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (pack.tag != null) 1.5.dp else 1.dp,
            color = if (pack.tag != null) NeonGold else ObsidianStroke
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBuy)
            .testTag("coin_pack_${pack.amountInr}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = NeonGold, modifier = Modifier.size(30.dp))
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${pack.coins} Coins",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        if (pack.tag != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = NeonPink.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, NeonPink)
                            ) {
                                Text(
                                    text = pack.tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = NeonPink,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text("UPI Instant Transfer Request", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NeonCyan.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, NeonCyan)
            ) {
                Text(
                    text = "₹${pack.amountInr}",
                    style = MaterialTheme.typography.titleLarge,
                    color = NeonCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun OrderHistoryCard(order: CoinOrder) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianStroke),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("₹${order.amountInr} • ${order.coinsRequested} Coins", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text("UTR: ${order.utrReference}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = NeonGold.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, NeonGold)
            ) {
                Text(
                    text = order.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpiPaymentSheet(
    pack: CoinPack,
    onCopyUpi: () -> Unit,
    onOpenUpiApp: () -> Unit,
    onSubmitOrder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var utr by remember { mutableStateOf("") }
    var utrError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "BUY ${pack.coins} COINS • ₹${pack.amountInr}",
                style = MaterialTheme.typography.headlineMedium,
                color = NeonGold
            )
            Text(
                text = "Send ₹${pack.amountInr} to the UPI ID below, then enter your transaction UTR/Reference ID so your order is logged securely.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, NeonCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(GameConstants.UPI_PAYEE_ID, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onCopyUpi) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UPI ID", tint = NeonCyan)
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenUpiApp,
                border = BorderStroke(1.2.dp, NeonPink),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("open_upi_app_button")
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = NeonPink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("OPEN UPI APP (₹${pack.amountInr})", style = MaterialTheme.typography.labelLarge, color = NeonPink)
            }

            OutlinedTextField(
                value = utr,
                onValueChange = {
                    utr = it.filter { ch -> ch.isLetterOrDigit() }.uppercase().take(24)
                    utrError = null
                },
                label = { Text("UPI UTR / Reference ID") },
                supportingText = {
                    Text(
                        text = utrError ?: "8–24 characters from your UPI receipt. Recorded as PENDING until verified.",
                        color = if (utrError != null) MaterialTheme.colorScheme.error else TextMuted
                    )
                },
                isError = utrError != null,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonGold,
                    unfocusedBorderColor = ObsidianStroke,
                    focusedLabelColor = NeonGold,
                    unfocusedLabelColor = TextSecondary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upi_utr_input")
            )

            NeonGradientButton(
                text = "SUBMIT PAYMENT ORDER",
                onClick = {
                    if (utr.length < 8) {
                        utrError = "Please enter a valid 8–24 character UTR / Reference ID."
                    } else {
                        onSubmitOrder(utr)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_upi_order_button")
            )

            Text(
                text = "Coins are credited only after payment verification (scanner integration coming soon).",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", text))
}

private fun launchUpiIntent(context: Context, pack: CoinPack, onMessage: (String) -> Unit) {
    val uri = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", GameConstants.UPI_PAYEE_ID)
        .appendQueryParameter("pn", GameConstants.UPI_PAYEE_NAME)
        .appendQueryParameter("am", pack.amountInr.toString())
        .appendQueryParameter("cu", "INR")
        .appendQueryParameter("tn", "NeonPop ${pack.coins} Coins")
        .build()
    val intent = Intent(Intent.ACTION_VIEW, uri)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onMessage("No UPI app found. Copy ${GameConstants.UPI_PAYEE_ID} and pay ₹${pack.amountInr} manually.")
    }
}
