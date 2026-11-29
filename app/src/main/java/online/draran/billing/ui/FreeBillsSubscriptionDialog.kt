package online.draran.billing.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalUriHandler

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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("FreeBills Subscription", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (premium) "Your ad-free subscription is active." else "Choose a plan and use FreeBills without advertisements.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (premium) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Premium active", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Banner and interstitial ads are disabled on this account.", color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    OutlinedButton(
                        onClick = { uriHandler.openUri("https://play.google.com/store/account/subscriptions?package=com.ghostgroup.freebills") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Manage subscription") }
                } else {
                    FreeBillsSubscriptionManager.plans.forEach { plan ->
                        val product = products.firstOrNull { it.productId == plan.productId }
                        val livePrice = product?.subscriptionOfferDetails
                            ?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(plan.duration, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(livePrice ?: plan.fallbackPrice, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        val activity = context.findActivity()
                                        if (activity != null) manager.purchase(activity, plan.productId)
                                    },
                                    enabled = product != null && !premium,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(if (product == null) "Not available yet" else "Continue") }
                            }
                        }
                    }
                    Text(
                        "All three plans include identical features. Only the subscription duration and price differ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
