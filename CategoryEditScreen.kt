package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Category
import com.example.data.model.ExpenseAppState
import com.example.data.model.SubCategory
import com.example.data.util.Formatters
import com.example.data.util.IconRegistry
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseChip
import com.example.ui.components.FieldLabel
import com.example.ui.components.IconBadge
import com.example.ui.theme.CategoryColorSwatches
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryEditScreen(
    state: ExpenseAppState,
    editCategoryId: String?,
    defaultType: String,
    busy: Boolean,
    onSave: (Category, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val existing = remember(editCategoryId, state.categories) {
        editCategoryId?.let { id -> state.categories.firstOrNull { it.id == id } }
    }
    val isEdit = existing != null

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: defaultType) }
    var iconKey by remember(existing?.id) { mutableStateOf(existing?.icon ?: "pricetag") }
    var colorHex by remember(existing?.id) { mutableStateOf(existing?.color ?: "#0E8F6E") }
    var subs by remember(existing?.id) { mutableStateOf(existing?.subs ?: emptyList()) }
    var newSubName by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val activeColor = parseHexColor(colorHex, colors.primary)

    fun addSubCategory() {
        val trimmed = newSubName.trim()
        if (trimmed.isNotEmpty() && subs.none { it.name.equals(trimmed, ignoreCase = true) }) {
            subs = subs + SubCategory(id = Formatters.generateId("sub"), name = trimmed)
        }
        newSubName = ""
    }

    if (showDeleteConfirm && existing != null) {
        ConfirmDialog(
            title = "Delete category",
            message = "Transactions in this category will become uncategorized.",
            confirmLabel = "Delete",
            onConfirm = { onDelete(existing.id) },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit category" else "New category", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.bg,
                    titleContentColor = colors.text,
                    navigationIconContentColor = colors.text
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                IconBadge(iconKey = iconKey, color = activeColor, size = 72.dp)
            }

            FieldLabel("Name")
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMsg = null
                },
                placeholder = { Text("e.g. Pets", color = colors.sub) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.card,
                    unfocusedContainerColor = colors.card,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!isEdit) {
                FieldLabel("Type")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseChip(
                        label = "Expense",
                        selected = type == "expense",
                        accentColor = colors.expense,
                        onClick = { type = "expense" }
                    )
                    ExpenseChip(
                        label = "Income",
                        selected = type == "income",
                        accentColor = colors.income,
                        onClick = { type = "income" }
                    )
                }
            }

            FieldLabel("Colour")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryColorSwatches.forEach { hex ->
                    val swColor = parseHexColor(hex)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(swColor)
                            .clickable { colorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (colorHex.equals(hex, ignoreCase = true)) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            FieldLabel("Icon")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconRegistry.CATEGORY_ICON_KEYS.forEach { key ->
                    val isSel = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSel) activeColor.copy(alpha = 0.18f) else colors.card)
                            .border(
                                width = 1.5.dp,
                                color = if (isSel) activeColor else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IconRegistry.resolve(key),
                            contentDescription = key,
                            tint = if (isSel) activeColor else colors.sub,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            FieldLabel("Sub-categories (${subs.size})")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(0.5.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp)
            ) {
                subs.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                        BasicTextField(
                            value = sub.name,
                            onValueChange = { updated ->
                                subs = subs.map { if (it.id == sub.id) it.copy(name = updated) else it }
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { subs = subs.filterNot { it.id == sub.id } },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove", tint = colors.expense)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    BasicTextField(
                        value = newSubName,
                        onValueChange = { newSubName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 15.sp),
                        cursorBrush = SolidColor(colors.primary),
                        decorationBox = { inner ->
                            Box {
                                if (newSubName.isEmpty()) {
                                    Text("Add sub-category", color = colors.sub, fontSize = 15.sp)
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Add",
                        color = colors.primary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = ::addSubCategory)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    color = colors.expense,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(22.dp))
            ExpenseButton(
                title = "Save category",
                icon = Icons.Rounded.Check,
                loading = busy,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        errorMsg = "Give the category a name."
                        return@ExpenseButton
                    }
                    val pending = newSubName.trim()
                    val finalSubs = if (pending.isNotEmpty() && subs.none { it.name.equals(pending, ignoreCase = true) }) {
                        subs + SubCategory(id = Formatters.generateId("sub"), name = pending)
                    } else subs
                    val cat = Category(
                        id = existing?.id.orEmpty(),
                        name = cleanName,
                        type = type,
                        icon = iconKey,
                        color = colorHex,
                        subs = finalSubs.filter { it.name.isNotBlank() }
                    )
                    onSave(cat, isEdit)
                }
            )

            if (isEdit) {
                Spacer(Modifier.height(10.dp))
                ExpenseButton(
                    title = "Delete category",
                    icon = Icons.Rounded.DeleteOutline,
                    kind = ExpenseButtonKind.Danger,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showDeleteConfirm = true }
                )
            }

            Spacer(Modifier.height(36.dp))
        }
    }
}
