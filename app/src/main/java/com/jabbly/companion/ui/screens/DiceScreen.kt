package com.jabbly.companion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jabbly.companion.ui.DiceRollEntry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiceScreen(
    history: List<DiceRollEntry>,
    onRoll: (count: Int, sides: Int, modifier: Int, label: String?) -> Unit,
) {
    var count by remember { mutableIntStateOf(1) }
    var modifier by remember { mutableIntStateOf(0) }
    val diceTypes = listOf(4, 6, 8, 10, 12, 20, 100)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quick Dice Roller", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Qty: $count", fontWeight = FontWeight.SemiBold)
                        OutlinedButton(onClick = { if (count > 1) count-- }) { Text("−") }
                        OutlinedButton(onClick = { if (count < 30) count++ }) { Text("+") }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val modStr = if (modifier > 0) "+$modifier" else "$modifier"
                        Text("Mod: $modStr", fontWeight = FontWeight.SemiBold)
                        OutlinedButton(onClick = { modifier-- }) { Text("−") }
                        OutlinedButton(onClick = { modifier++ }) { Text("+") }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        diceTypes.forEach { sides ->
                            Button(onClick = { onRoll(count, sides, modifier, null) }) {
                                Text("d$sides")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Recent Rolls (${history.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(history, key = { it.id }) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(entry.title, fontWeight = FontWeight.Bold)
                        Text(entry.detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        entry.total.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
