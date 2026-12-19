package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.maisha.game.ui.theme.icons.rounded.AccountBalance
import com.maisha.game.ui.theme.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import com.maisha.game.ui.theme.icons.rounded.CloudOff
import com.maisha.game.ui.theme.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.Lock
import com.maisha.game.ui.theme.icons.rounded.MonetizationOn
import com.maisha.game.ui.theme.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.maisha.game.R
import com.maisha.game.billing.BillingProducts
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynastyVaultStoreSheet(
    character: Character,
    billingProducts: Map<String, ProductDetails>,
    isBillingConnected: Boolean,
    isBillingAvailable: Boolean,
    isAdFree: Boolean,
    isCreatorPass: Boolean,
    onPurchaseProduct: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val country = CountryCatalog.getCountry(character.countryCode)

    SheetScaffold(
        title = stringResource(R.string.store_vault_title),
        subtitle = stringResource(R.string.store_vault_subtitle),
        leadingIcon = AppIcons.BankVault,
        tone = Tone.POSITIVE,
        context = MaishaContext.FINANCE,
        sheetState = sheetState,
        onDismiss = onDismiss,
        modifier = modifier
    ) {
            // Offline / Play Store unavailable notice (non-blocking inline notice with Jua)
            if (!isBillingConnected || !isBillingAvailable) {
                InlineOfflineFlavorNotice(
                    body = stringResource(R.string.store_offline_notice)
                )
            }

            // Ad-Free Dynasty Thank-You celebration banner
            if (isAdFree) {
                AdFreeThankYouBanner()
            }

            // Section 1: Permanent Dynasty Unlocks
            Text(
                text = stringResource(R.string.store_permanent_unlocks),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaishaKitTheme.tokens.inkPrimary
            )

            // Ad-Free Card
            StoreItemCard(
                title = stringResource(R.string.store_ad_free_title),
                description = stringResource(R.string.store_ad_free_desc),
                icon = Icons.Rounded.Block,
                accentColor = TealPrimary,
                isOwned = isAdFree,
                formattedPrice = billingProducts[BillingProducts.PRODUCT_UNLOCK_AD_FREE]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice ?: "$2.99",
                onPurchase = { onPurchaseProduct(BillingProducts.PRODUCT_UNLOCK_AD_FREE) }
            )

            // Creator Pass Card
            StoreItemCard(
                title = stringResource(R.string.store_creator_pass_title),
                description = stringResource(R.string.store_creator_pass_desc),
                icon = Icons.Rounded.Star,
                accentColor = MaishaKitTheme.tokens.warning.accent,
                isOwned = isCreatorPass,
                formattedPrice = billingProducts[BillingProducts.PRODUCT_UNLOCK_CREATOR_PASS]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice ?: "$4.99",
                onPurchase = { onPurchaseProduct(BillingProducts.PRODUCT_UNLOCK_CREATOR_PASS) }
            )

            // Section 2: Country-Scaled Cash Vouchers
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.store_cash_vouchers),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
                Text(
                    text = "Values dynamically scaled for ${country.displayName} (${country.currencyCode})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkTertiary
                )
            }

            // Starter Voucher
            val starterUnits = EconomyScaler.scaleAmount(
                BillingProducts.BASE_CASH_STARTER_KENYA,
                character.countryCode
            )
            StoreVoucherCard(
                title = stringResource(R.string.store_starter_title),
                creditAmount = formatMoney(starterUnits, character.countryCode),
                icon = Icons.Rounded.MonetizationOn,
                accentColor = MaishaKitTheme.tokens.positive.accent,
                formattedPrice = billingProducts[BillingProducts.PRODUCT_CASH_STARTER]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice ?: "$0.99",
                onPurchase = { onPurchaseProduct(BillingProducts.PRODUCT_CASH_STARTER) }
            )

            // Fortune Voucher
            val fortuneUnits = EconomyScaler.scaleAmount(
                BillingProducts.BASE_CASH_FORTUNE_KENYA,
                character.countryCode
            )
            StoreVoucherCard(
                title = stringResource(R.string.store_fortune_title),
                creditAmount = formatMoney(fortuneUnits, character.countryCode),
                icon = Icons.Rounded.LocalAtm,
                accentColor = TealPrimary,
                formattedPrice = billingProducts[BillingProducts.PRODUCT_CASH_FORTUNE]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice ?: "$2.99",
                onPurchase = { onPurchaseProduct(BillingProducts.PRODUCT_CASH_FORTUNE) }
            )

            // Tycoon Voucher
            val tycoonUnits = EconomyScaler.scaleAmount(
                BillingProducts.BASE_CASH_TYCOON_KENYA,
                character.countryCode
            )
            StoreVoucherCard(
                title = stringResource(R.string.store_tycoon_title),
                creditAmount = formatMoney(tycoonUnits, character.countryCode),
                icon = Icons.Rounded.AccountBalance,
                accentColor = MaishaKitTheme.tokens.warning.accent,
                formattedPrice = billingProducts[BillingProducts.PRODUCT_CASH_TYCOON]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice ?: "$9.99",
                onPurchase = { onPurchaseProduct(BillingProducts.PRODUCT_CASH_TYCOON) }
            )
    }
}

@Composable
private fun StoreItemCard(
    title: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    isOwned: Boolean,
    formattedPrice: String,
    onPurchase: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.inkTertiary
                )
            }
            if (isOwned) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaishaKitTheme.tokens.positive.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.store_owned),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.positive.accent
                        )
                    }
                }
            } else {
                Button(
                    onClick = onPurchase,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
                    Text(
                        text = formattedPrice,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreVoucherCard(
    title: String,
    creditAmount: String,
    icon: ImageVector,
    accentColor: Color,
    formattedPrice: String,
    onPurchase: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.store_credits_scaled, creditAmount),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
            }
            Button(
                onClick = onPurchase,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text(
                    text = formattedPrice,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
