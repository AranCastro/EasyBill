package online.draran.billing.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun FreeBillsSubscriptionDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val manager = FreeBillsSubscriptionManager
    val premium by manager.isPremium.collectAsState()
    val products by manager.products.collectAsState()
    val message by manager.message.collectAsState()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) {
        manager.initialize(context)
        manager.refresh()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text("👑", fontSize = 34.sp)
                        Text(
                            "FreeBills Premium",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            if (premium) "Your ad-free subscription is active."
                            else "Less distraction. More focus on your business.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                if (premium) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Premium active", fontWeight = FontWeight.Bold)
                            Text("Banner and interstitial advertisements are disabled on this account.")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            uriHandler.openUri("https://play.google.com/store/account/subscriptions?package=com.ghostgroup.freebills")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Manage subscription") }
                } else {
                    Text(
                        "Choose your duration",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Every plan includes the same ad-free benefits. Only the validity and price change.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FreeBillsSubscriptionManager.plans.forEach { plan ->
                        val product = products.firstOrNull { it.productId == plan.productId }
                        val livePrice = product?.subscriptionOfferDetails
                            ?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                        val isYearly = plan.productId == FreeBillsSubscriptionManager.YEARLY_ID
                        val isQuarterly = plan.productId == FreeBillsSubscriptionManager.QUARTERLY_ID

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isYearly) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            plan.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            plan.duration,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            livePrice ?: plan.fallbackPrice,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        if (isYearly) {
                                            Text("BEST VALUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        } else if (isQuarterly) {
                                            Text("POPULAR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("✓  No banner advertisements", style = MaterialTheme.typography.bodyMedium)
                                    Text("✓  No interstitial ads after saving bills", style = MaterialTheme.typography.bodyMedium)
                                    Text("✓  Uninterrupted billing and invoice workflow", style = MaterialTheme.typography.bodyMedium)
                                    Text("✓  Keep using sales, inventory and business reports", style = MaterialTheme.typography.bodyMedium)
                                }
                                Button(
                                    onClick = {
                                        val activity = context.findActivity()
                                        if (activity != null) manager.purchase(activity, plan.productId)
                                    },
                                    enabled = product != null && !premium,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(if (product == null) "Available on Google Play soon" else "Choose ${plan.title}")
                                }
                            }
                        }
                    }
                    Text(
                        "Subscriptions are billed and managed by Google Play. Plans become purchasable after their products are published and activated in Play Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(1.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close")
                }
            }
        }
    }
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
