package com.puneet.soundbox.phone.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.puneet.soundbox.phone.database.PaymentEventEntity
import com.puneet.soundbox.phone.ui.components.StatusChip
import com.puneet.soundbox.phone.ui.components.TransactionRowItem
import com.puneet.soundbox.phone.ui.theme.AccentBlue
import com.puneet.soundbox.phone.ui.theme.AccentGreen
import com.puneet.soundbox.phone.ui.theme.DarkBgPrimary
import com.puneet.soundbox.phone.ui.theme.DarkBorder
import com.puneet.soundbox.phone.ui.theme.DarkSurface
import com.puneet.soundbox.phone.ui.theme.DarkSurfaceElevated
import com.puneet.soundbox.phone.ui.theme.TextPrimary
import com.puneet.soundbox.phone.ui.theme.TextSecondary
import com.puneet.soundbox.phone.ui.theme.TextTertiary
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.utilities.CurrencyUtils
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionHistoryScreen(
    allEventsFlow: StateFlow<List<PaymentEventEntity>>,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val events by allEventsFlow.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // "ALL", "VERIFIED", "UNVERIFIED"
    var selectedDetailEvent by remember { mutableStateOf<PaymentEventEntity?>(null) }

    val filteredEvents = events.filter { event ->
        val matchesFilter = when (selectedFilter) {
            "VERIFIED" -> event.verificationStatus == "VERIFIED"
            "UNVERIFIED" -> event.verificationStatus == "UNVERIFIED"
            else -> true
        }
        val matchesSearch = if (searchQuery.isBlank()) true else {
            event.source.contains(searchQuery, ignoreCase = true) ||
            (event.senderDisplayName?.contains(searchQuery, ignoreCase = true) == true) ||
            (event.transactionReference?.contains(searchQuery, ignoreCase = true) == true) ||
            event.amount.toString().contains(searchQuery)
        }
        matchesFilter && matchesSearch
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Transaction History",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            IconButton(
                onClick = { exportCsv(context, filteredEvents) }
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = "Export CSV",
                    tint = AccentGreen
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by amount, sender, or ref no...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = TextSecondary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = TextSecondary
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkSurface,
                unfocusedContainerColor = DarkSurface,
                focusedBorderColor = AccentGreen,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filter chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All", "VERIFIED" to "Verified Only", "UNVERIFIED" to "Unverified Alerts").forEach { (key, label) ->
                val isSelected = selectedFilter == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) AccentGreen else DarkSurfaceElevated)
                        .clickable { selectedFilter = key }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) DarkBgPrimary else TextSecondary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 40.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = "No matching transactions found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextTertiary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredEvents) { event ->
                    TransactionRowItem(
                        sourceName = event.source,
                        senderName = event.senderDisplayName,
                        amount = event.amount,
                        timestamp = event.timestamp,
                        status = try {
                            VerificationStatus.valueOf(event.verificationStatus)
                        } catch (e: Exception) {
                            VerificationStatus.UNVERIFIED
                        },
                        isDemo = event.isDemo,
                        onClick = { selectedDetailEvent = event }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    selectedDetailEvent?.let { event ->
        TransactionDetailDialog(
            event = event,
            onDismiss = { selectedDetailEvent = null }
        )
    }
}

@Composable
fun TransactionDetailDialog(
    event: PaymentEventEntity,
    onDismiss: () -> Unit
) {
    val dateStr = SimpleDateFormat("dd MMMM yyyy, hh:mm:ss a", Locale.getDefault()).format(Date(event.timestamp))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = {
            Text(
                text = "Transaction Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailRow("Amount", CurrencyUtils.formatINR(event.amount), isHighlight = true)
                DetailRow("Status", event.verificationStatus)
                DetailRow("Source Feed", event.source)
                DetailRow("Sender / Bank", event.senderDisplayName ?: "Not Available")
                DetailRow("Transaction Ref (UTR)", event.transactionReference ?: "Not extracted")
                DetailRow("Account", event.accountSuffix ?: "N/A")
                DetailRow("Timestamp", dateStr)
                DetailRow("Synced to TV", if (event.syncedToTv) "Yes" else "No")
                DetailRow("Event ID", event.eventId)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
            ) {
                Text("Close", color = DarkBgPrimary)
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String, isHighlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Normal,
            color = if (isHighlight) AccentGreen else TextPrimary
        )
    }
}

private fun exportCsv(context: Context, events: List<PaymentEventEntity>) {
    val csvHeader = "EventId,Timestamp,Source,Amount,Currency,Status,Sender,Reference,Synced\n"
    val csvBody = events.joinToString("\n") { e ->
        "${e.eventId},${e.timestamp},${e.source},${e.amount},${e.currency},${e.verificationStatus},\"${e.senderDisplayName.orEmpty()}\",\"${e.transactionReference.orEmpty()}\",${e.syncedToTv}"
    }
    val content = csvHeader + csvBody

    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, content)
        type = "text/csv"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Export PayDhwani CSV")
    context.startActivity(shareIntent)
}

