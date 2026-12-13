package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseAppState
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.IconBadge
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(
    state: ExpenseAppState,
    onAddCategory: (String) -> Unit,
    onEditCategory: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    var activeType by remember { mutableStateOf("expense") }

    val usageCounts = remember(state.frequent) {
        val map = mutableMapOf<String, Int>()
        state.frequent.forEach { f ->
            map[f.categoryId] = (map[f.categoryId] ?: 0) + f.count
        }
        map
    }

    val list = remember(state.categories, activeType, usageCounts) {
        state.categories
            .filter { it.type == activeType }
            .sortedByDescending { usageCounts[it.id] ?: 0 }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text("Categories", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onAddCategory(activeType) }) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = "Add category", tint = colors.primary, modifier = Modifier.size(28.dp))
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 50.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseChip(
                        label = "Expense categories",
                        selected = activeType == "expense",
                        accentColor = colors.expense,
                        onClick = { activeType = "expense" }
                    )
                    ExpenseChip(
                        label = "Income categories",
                        selected = activeType == "income",
                        accentColor = colors.income,
                        onClick = { activeType = "income" }
                    )
                }
                Text(
                    text = "Sorted by how often you use them. Tap one to edit its sub-categories.",
                    color = colors.sub,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            items(list, key = { it.id }) { cat ->
                val catColor = parseHexColor(cat.color, colors.primary)
                val count = usageCounts[cat.id] ?: 0
                ExpenseCard(
                    contentPadding = 14.dp,
                    onClick = { onEditCategory(cat.id) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconBadge(iconKey = cat.icon, color = catColor, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.name,
                                color = colors.text,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                            Text(
                                text = "$count transactions · ${cat.subs.size} sub-categories",
                                color = colors.sub,
                                fontSize = 12.5.sp
                            )
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = colors.sub, modifier = Modifier.size(19.dp))
                    }
                    if (cat.subs.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            cat.subs.forEach { sub ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(catColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = sub.name,
                                        color = colors.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
