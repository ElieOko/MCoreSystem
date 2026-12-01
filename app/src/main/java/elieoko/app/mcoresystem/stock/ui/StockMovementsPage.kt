package elieoko.app.mcoresystem.stock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import elieoko.app.mcoresystem.presentation.ui.theme.AccentTeal
import elieoko.app.mcoresystem.presentation.ui.theme.AccentViolet
import elieoko.app.mcoresystem.presentation.ui.theme.BluePrimary
import elieoko.app.mcoresystem.presentation.ui.theme.ErrorColor
import elieoko.app.mcoresystem.presentation.ui.theme.StatusPending
import elieoko.app.mcoresystem.stock.StockRules
import elieoko.app.mcoresystem.stock.StockViewModel
import elieoko.app.mcoresystem.stock.data.MovementType
import elieoko.app.mcoresystem.stock.data.StockMovement

@Composable
fun StockMovementsPage(
    viewModel: StockViewModel,
    onlyCurrentLivreur: Boolean = false,
    onBack: () -> Unit
) {
    val movements by viewModel.movements.collectAsState()
    val session by viewModel.session.collectAsState()
    var deleting by remember { mutableStateOf<StockMovement?>(null) }
    val visible = if (onlyCurrentLivreur) {
        movements.filter { it.livreurId == session?.livreurId }
    } else {
        movements
    }
    StockScaffold(title = "Mouvements", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visible.isEmpty()) {
                item { EmptyHint("Les entrées, dons de mini-stock, retours et sorties apparaîtront ici.") }
            }
            items(visible, key = { it.id }) { movement ->
                val type = MovementType.from(movement.type)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            TypeBadge(type.label, colorFor(type))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(movement.createdOn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                IconButton(onClick = { deleting = movement }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Supprimer l'opération",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Text(movement.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${StockRules.formatQty(movement.quantity)}" +
                                (movement.livreurName?.let { " • $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (movement.orderId != null) {
                            Text(
                                "Lié à la commande n°${movement.orderId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (movement.note.isNotBlank()) {
                            Text(movement.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    deleting?.let { movement ->
        ConfirmDialog(
            title = "Supprimer l'opération",
            message = "« ${movement.productName} » (${StockRules.formatQty(movement.quantity)}) sera retiré et les stocks seront remis comme avant cette opération.",
            onConfirm = {
                deleting = null
                viewModel.deleteMovement(movement)
            },
            onDismiss = { deleting = null }
        )
    }
}

private fun colorFor(type: MovementType): Color = when (type) {
    MovementType.ENTREE -> AccentTeal
    MovementType.RETRAIT -> ErrorColor
    MovementType.DOTATION -> BluePrimary
    MovementType.RETOUR -> StatusPending
    MovementType.SORTIE -> AccentViolet
}
