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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import elieoko.app.mcoresystem.stock.StockRules
import elieoko.app.mcoresystem.stock.StockViewModel
import elieoko.app.mcoresystem.stock.data.StockProduct

@Composable
fun StockProductsPage(viewModel: StockViewModel, onBack: () -> Unit) {
    val products by viewModel.products.collectAsState()
    val lines by viewModel.miniStocks.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StockProduct?>(null) }
    var receiving by remember { mutableStateOf<StockProduct?>(null) }
    var withdrawing by remember { mutableStateOf<StockProduct?>(null) }
    var deleting by remember { mutableStateOf<StockProduct?>(null) }

    StockScaffold(
        title = "Articles",
        onBack = onBack,
        floatingAction = { StockFab(Icons.Default.Add, "Nouvel article") { creating = true } }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (products.isEmpty()) {
                item { EmptyHint("Aucun article. Ajoutez le stock du dépôt, puis donnez-en aux livreurs.") }
            }
            items(products, key = { it.id }) { product ->
                val distributed = viewModel.distributedQuantity(product.id, lines)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Dépôt : ${StockRules.formatQty(product.centralQuantity)} ${product.unit}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Montant : ${StockRules.formatAmount(product.unitPrice)} / ${product.unit} • valeur ${StockRules.formatAmount(product.centralQuantity * product.unitPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Chez les livreurs : ${StockRules.formatQty(distributed)} ${product.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { receiving = product }) { Text("Entrée") }
                            TextButton(onClick = { withdrawing = product }) { Text("Retrait") }
                            IconButton(onClick = { editing = product }) {
                                Icon(Icons.Default.Edit, contentDescription = "Modifier")
                            }
                            IconButton(onClick = { deleting = product }) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer")
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        ProductFormDialog(
            title = "Nouvel article",
            name = "",
            unit = "pièce",
            showInitial = true,
            existingNames = products.map { it.name },
            onDismiss = { creating = false },
            onSave = { name, unit, initial, price ->
                creating = false
                viewModel.createProduct(name, unit, initial, price)
            }
        )
    }
    editing?.let { product ->
        ProductFormDialog(
            title = "Modifier l'article",
            name = product.name,
            unit = product.unit,
            price = StockRules.formatAmount(product.unitPrice),
            showInitial = false,
            existingNames = products.filter { it.id != product.id }.map { it.name },
            onDismiss = { editing = null },
            onSave = { name, unit, _, price ->
                editing = null
                viewModel.renameProduct(product, name, unit, price)
            }
        )
    }
    receiving?.let { product ->
        QuantityActionDialog(
            title = "Entrée dépôt",
            hint = "${product.name} — dépôt actuel : ${StockRules.formatQty(product.centralQuantity)} ${product.unit}",
            confirmLabel = "Enregistrer",
            available = null,
            onConfirmValid = { quantity, note ->
                receiving = null
                viewModel.receiveStock(product, quantity, note)
            },
            onDismiss = { receiving = null }
        )
    }
    withdrawing?.let { product ->
        QuantityActionDialog(
            title = "Retrait dépôt",
            hint = "${product.name} — dépôt actuel : ${StockRules.formatQty(product.centralQuantity)} ${product.unit}. Le retrait ne touche pas les mini-stocks.",
            confirmLabel = "Retirer",
            available = product.centralQuantity,
            onConfirmValid = { quantity, note ->
                withdrawing = null
                viewModel.withdrawStock(product, quantity, note)
            },
            onDismiss = { withdrawing = null }
        )
    }
    deleting?.let { product ->
        val distributed = viewModel.distributedQuantity(product.id, lines)
        var deleteError by remember(product.id) { mutableStateOf<String?>(null) }
        ConfirmDialog(
            title = "Supprimer l'article",
            message = if (StockRules.isGone(product.centralQuantity) && StockRules.isGone(distributed)) {
                "« ${product.name} » n'a plus de quantité. Il sera retiré de cet espace."
            } else {
                "« ${product.name} » ne peut être supprimé que lorsque la quantité au dépôt et chez les livreurs est à zéro."
            },
            error = deleteError,
            onConfirm = {
                val problem = StockRules.productDeleteError(
                    product.name, product.centralQuantity, distributed, product.unit
                )
                if (problem != null) {
                    deleteError = problem
                } else {
                    deleting = null
                    viewModel.deleteProduct(product)
                }
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun ProductFormDialog(
    title: String,
    name: String,
    unit: String,
    price: String = "",
    showInitial: Boolean,
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var nameValue by remember { mutableStateOf(name) }
    var unitValue by remember { mutableStateOf(unit) }
    var priceValue by remember { mutableStateOf(price) }
    var initial by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(
        title = title,
        error = error,
        onDismiss = onDismiss,
        onConfirm = {
            val problem = StockRules.articleFormError(
                nameValue, initial, priceValue, existingNames, showInitial
            )
            if (problem != null) {
                error = problem
            } else {
                onSave(nameValue, unitValue, initial, priceValue)
            }
        }
    ) {
        LabeledField("Nom", nameValue, { nameValue = it; error = null }, "Ex. Pain, Eau", isError = error != null)
        LabeledField("Unité", unitValue, { unitValue = it; error = null }, "pièce, carton, kg")
        LabeledField("Prix unitaire", priceValue, { priceValue = it; error = null }, "0", KeyboardType.Decimal)
        if (showInitial) {
            LabeledField("Quantité initiale au dépôt", initial, { initial = it; error = null }, "0", KeyboardType.Decimal)
        }
    }
}

@Composable
private fun QuantityActionDialog(
    title: String,
    hint: String,
    confirmLabel: String,
    available: Double?,
    onConfirmValid: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var quantity by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    QuantityDialog(
        title = title,
        hint = hint,
        confirmLabel = confirmLabel,
        quantity = quantity,
        note = note,
        error = error,
        onQuantity = { quantity = it; error = null },
        onNote = { note = it },
        onConfirm = {
            val problem = StockRules.quantityFormError(quantity, available)
            if (problem != null) {
                error = problem
            } else {
                onConfirmValid(quantity, note)
            }
        },
        onDismiss = onDismiss
    )
}
