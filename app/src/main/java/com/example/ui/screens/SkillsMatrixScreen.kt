package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SkillTier
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.SkillProgressRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@Composable
fun SkillsMatrixScreen(
    skills: List<com.example.model.SkillMetric>,
    onStartTopicQuiz: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    var query by remember { mutableStateOf("") }
    var selectedTier by remember { mutableStateOf<SkillTier?>(null) }

    val strongCount = skills.count { it.tier == SkillTier.STRONG }
    val growingCount = skills.count { it.tier == SkillTier.DEVELOPING }
    val weakCount = skills.count { it.tier == SkillTier.WEAK }

    val filtered = skills.filter { skill ->
        val matchesTier = selectedTier == null || skill.tier == selectedTier
        val matchesQuery = query.isBlank() ||
            skill.name.contains(query, ignoreCase = true) ||
            skill.domain.contains(query, ignoreCase = true)
        matchesTier && matchesQuery
    }.sortedByDescending { it.masteryPercent }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Skills Matrix",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Track mastery tiers across every computer science and AI domain.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Summary distribution pills
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    label = "$strongCount Strong",
                    containerColor = ext.masteryContainer,
                    contentColor = ext.onMasteryContainer
                )
                StatusPill(
                    label = "$growingCount Growing",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                StatusPill(
                    label = "$weakCount Weak",
                    containerColor = ext.gapContainer,
                    contentColor = ext.onGapContainer
                )
            }
        }

        // Search input + Tier filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search skills or domains...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skills_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTier == null,
                            onClick = { selectedTier = null },
                            label = { Text("All (${skills.size})") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTier == SkillTier.WEAK,
                            onClick = { selectedTier = SkillTier.WEAK },
                            label = { Text("Weak ($weakCount)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTier == SkillTier.DEVELOPING,
                            onClick = { selectedTier = SkillTier.DEVELOPING },
                            label = { Text("Growing ($growingCount)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTier == SkillTier.STRONG,
                            onClick = { selectedTier = SkillTier.STRONG },
                            label = { Text("Strong ($strongCount)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = "No matching skills found for \"$query\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        filtered.forEach { skill ->
                            SkillProgressRow(
                                skill = skill,
                                onPracticeClick = { onStartTopicQuiz(skill.topicKey) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
