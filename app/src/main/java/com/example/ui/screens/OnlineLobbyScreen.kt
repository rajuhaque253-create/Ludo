package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.ui.OnlineLobbyUiState
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.RoyalCardElevated
import com.example.ui.theme.RoyalCardSurface
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalTextMuted

@Composable
fun OnlineLobbyScreen(
    currentUserId: String,
    lobbyState: OnlineLobbyUiState,
    onCreateRoom: (Int) -> Unit,
    onJoinRoom: (String) -> Unit,
    onLeaveRoom: () -> Unit,
    onStartOnlineMatch: (Boolean) -> Unit,
    onBackHome: () -> Unit,
    onOpenSettings: () -> Unit
) {
    BackHandler { onBackHome() }

    var selectedMaxPlayers by remember { mutableIntStateOf(4) }
    var joinCodeInput by remember { mutableStateOf("") }
    var fillWithAi by remember { mutableStateOf(true) }
    var copiedNotice by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackHome,
                        modifier = Modifier.testTag("online_home_button")
                    ) {
                        Icon(Icons.Default.Home, contentDescription = "Home", tint = RoyalGold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Online Private Rooms",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RoyalCream,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("online_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = RoyalCream)
                    }
                }
            }

            if (lobbyState.errorMessage != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = LudoRed.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, LudoRed, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = lobbyState.errorMessage,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            val room = lobbyState.room
            if (room == null) {
                // CREATE PRIVATE ROOM CARD
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, RoyalGold.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Create Private Room",
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalGold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Generate a 6-character code and invite friends to join.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalTextMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(2, 3, 4).forEach { count ->
                                    FilterChip(
                                        selected = selectedMaxPlayers == count,
                                        onClick = { selectedMaxPlayers = count },
                                        label = { Text("$count Players") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalGold,
                                            selectedLabelColor = RoyalNavyDark,
                                            containerColor = RoyalNavyDark.copy(alpha = 0.55f),
                                            labelColor = RoyalCream
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("online_player_count_$count")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onCreateRoom(selectedMaxPlayers) },
                                enabled = !lobbyState.isBusy,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGold,
                                    contentColor = RoyalNavyDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("create_room_button")
                            ) {
                                if (lobbyState.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = RoyalNavyDark,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.AddCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Create Private Room", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // JOIN BY ROOM CODE CARD
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, LudoBlue.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Join with Room Code",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Enter the 6-character code shared by your friend.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalTextMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = joinCodeInput,
                                onValueChange = { raw ->
                                    joinCodeInput = raw.uppercase()
                                        .filter { it.isLetterOrDigit() }
                                        .take(6)
                                },
                                singleLine = true,
                                label = { Text("6-Character Room Code") },
                                placeholder = { Text("e.g. K7P9M2") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LudoBlue,
                                    unfocusedBorderColor = RoyalTextMuted.copy(alpha = 0.45f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_code_input")
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onJoinRoom(joinCodeInput) },
                                enabled = !lobbyState.isBusy && joinCodeInput.length == 6,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LudoBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("join_room_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Join Private Room", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // ACTIVE WAITING ROOM LOBBY
                val isHost = room.hostUid == currentUserId
                val activeSeats = LudoEngine.activeSeatsForPlayerCount(room.maxPlayers.toInt().coerceIn(2, 4))

                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalCardElevated),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, RoyalGold, RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "PRIVATE ROOM CODE",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalTextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = room.roomCode,
                                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 6.sp),
                                color = RoyalGold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(room.roomCode))
                                        copiedNotice = true
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("copy_room_code_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = RoyalGold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (copiedNotice) "Copied!" else "Copy", color = RoyalCream)
                                }
                                Button(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Join my Ludo Royale match! Room Code: ${room.roomCode}"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Room Code"))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LudoBlue,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("share_room_code_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }

                // Players Seated List
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Players (${room.memberUids.size}/${room.maxPlayers} Joined)",
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalCream
                            )
                            activeSeats.forEach { seatIdx ->
                                val color = PlayerColor.fromSeat(seatIdx)
                                val seatType = room.seatTypes.getOrElse(seatIdx) { "EMPTY" }
                                val seatName = room.seatNames.getOrElse(seatIdx) { "Waiting for player..." }
                                val occupied = seatType != "EMPTY"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(RoyalNavyDark.copy(alpha = 0.55f))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (occupied) color.mainColor else color.mainColor.copy(alpha = 0.25f)
                                            )
                                            .border(2.dp, Color.White, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = if (occupied) seatName else "Open ${color.label} Seat",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (occupied) Color.White else RoyalTextMuted,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (occupied) "READY" else "OPEN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (occupied) LudoGreen else RoyalTextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Host or Guest Controls
                item {
                    if (isHost) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Fill open seats with Smart AI",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Lets you start immediately even before all friends join",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RoyalTextMuted
                                    )
                                }
                                Switch(
                                    checked = fillWithAi,
                                    onCheckedChange = { fillWithAi = it }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { onStartOnlineMatch(fillWithAi) },
                            enabled = !lobbyState.isBusy && (fillWithAi || room.memberUids.size >= 2),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LudoGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("start_online_match_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Online Match", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "Waiting for host to start the match...",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onLeaveRoom,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("leave_room_button")
                    ) {
                        Text(
                            text = if (isHost) "Close Room" else "Leave Room",
                            color = LudoRed
                        )
                    }
                }
            }
        }
    }
}
