package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.GameMode
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.PlayerSeat
import com.example.game.SeatType
import com.example.ui.theme.RoyalCardSurface
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalTextMuted

@Composable
fun LocalSetupScreen(
    defaultVsAi: Boolean,
    defaultUserName: String,
    onBackHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartMatch: (GameMode, List<PlayerSeat>) -> Unit
) {
    BackHandler { onBackHome() }

    var playerCount by remember { mutableIntStateOf(4) }
    val names = remember(defaultUserName, defaultVsAi) {
        mutableStateListOf(
            defaultUserName.ifBlank { "Player 1" },
            if (defaultVsAi) "Bot Green" else "Player 2",
            if (defaultVsAi) "Bot Yellow" else "Player 3",
            if (defaultVsAi) "Bot Blue" else "Player 4"
        )
    }
    val seatTypes = remember(defaultVsAi) {
        mutableStateListOf(
            SeatType.HUMAN,
            if (defaultVsAi) SeatType.AI else SeatType.HUMAN,
            if (defaultVsAi) SeatType.AI else SeatType.HUMAN,
            if (defaultVsAi) SeatType.AI else SeatType.HUMAN
        )
    }

    val activeSeats = LudoEngine.activeSeatsForPlayerCount(playerCount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RoyalIndigo, RoyalNavyDark)))
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackHome,
                        modifier = Modifier.testTag("setup_home_button")
                    ) {
                        Icon(Icons.Default.Home, contentDescription = "Home", tint = RoyalGold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (defaultVsAi) "Match vs Computer AI" else "Pass & Play Match",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RoyalCream,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("setup_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = RoyalCream)
                    }
                }
            }

            // Player Count Picker
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Number of Players",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(2, 3, 4).forEach { count ->
                                val selected = playerCount == count
                                FilterChip(
                                    selected = selected,
                                    onClick = { playerCount = count },
                                    label = {
                                        Text(
                                            "$count Players",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = RoyalNavyDark,
                                        containerColor = RoyalNavyDark.copy(alpha = 0.6f),
                                        labelColor = RoyalCream
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("player_count_$count")
                                )
                            }
                        }
                    }
                }
            }

            // Seat Customization Cards
            activeSeats.forEach { seatIdx ->
                item(key = "seat_$seatIdx") {
                    val color = PlayerColor.fromSeat(seatIdx)
                    val isAi = seatTypes[seatIdx] == SeatType.AI
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, color.mainColor.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(color.mainColor)
                                    .border(2.dp, Color.White, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            OutlinedTextField(
                                value = names[seatIdx],
                                onValueChange = { names[seatIdx] = it.take(20) },
                                singleLine = true,
                                label = { Text("${color.label} Name") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = color.mainColor,
                                    unfocusedBorderColor = RoyalTextMuted.copy(alpha = 0.4f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedLabelColor = color.mainColor,
                                    unfocusedLabelColor = RoyalTextMuted
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("seat_name_input_$seatIdx")
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isAi) RoyalIndigo else color.mainColor.copy(alpha = 0.25f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isAi) RoyalGold else color.mainColor,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        val nextType = if (isAi) SeatType.HUMAN else SeatType.AI
                                        seatTypes[seatIdx] = nextType
                                        if (nextType == SeatType.AI && names[seatIdx].startsWith("Player")) {
                                            names[seatIdx] = "Bot ${color.label}"
                                        } else if (nextType == SeatType.HUMAN && names[seatIdx].startsWith("Bot")) {
                                            names[seatIdx] = if (seatIdx == 0) defaultUserName.ifBlank { "Player 1" } else "Player ${seatIdx + 1}"
                                        }
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag("seat_type_toggle_$seatIdx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isAi) Icons.Default.SmartToy else Icons.Default.Person,
                                        contentDescription = if (isAi) "AI Bot" else "Human",
                                        tint = if (isAi) RoyalGold else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isAi) "AI" else "Human",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        val allSeats = (0..3).map { seatIdx ->
                            val color = PlayerColor.fromSeat(seatIdx)
                            if (seatIdx in activeSeats) {
                                PlayerSeat(
                                    color = color,
                                    name = names[seatIdx].trim().ifBlank { color.label },
                                    type = seatTypes[seatIdx]
                                )
                            } else {
                                PlayerSeat(color = color, name = "Empty", type = SeatType.EMPTY)
                            }
                        }
                        val hasAi = allSeats.any { it.type == SeatType.AI }
                        onStartMatch(
                            if (hasAi) GameMode.VS_AI else GameMode.PASS_AND_PLAY,
                            allSeats
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = RoyalNavyDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("play_match_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start Ludo Match",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
