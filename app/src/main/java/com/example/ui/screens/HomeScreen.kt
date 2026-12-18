package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OnlineRoom
import com.example.data.UserProfile
import com.example.ui.UiState
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalCardElevated
import com.example.ui.theme.RoyalCardSurface
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalTextMuted

@Composable
fun HomeScreen(
    playerName: String,
    profileState: UiState<UserProfile?>,
    activeRoomsState: UiState<List<OnlineRoom>>,
    onPlayVsAi: () -> Unit,
    onPlayPassAndPlay: () -> Unit,
    onOpenOnlineLobby: () -> Unit,
    onRejoinRoom: (OnlineRoom) -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val activeRooms = (activeRoomsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(RoyalIndigo, RoyalNavyDark))
            )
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
            // Top Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(RoyalGold.copy(alpha = 0.2f))
                            .border(2.dp, RoyalGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Royal crest",
                            tint = RoyalGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LUDO ROYALE",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalGold
                        )
                        Text(
                            text = "Welcome, $playerName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoyalTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = RoyalCream
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("home_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign out",
                            tint = RoyalTextMuted
                        )
                    }
                }
            }

            // Career Score Summary Strip
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RoyalGold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBadge(
                            label = "Royal Score",
                            value = "${profile?.totalScore ?: 0}",
                            accent = RoyalGold
                        )
                        StatBadge(
                            label = "Wins",
                            value = "${profile?.wins ?: 0}",
                            accent = LudoGreen
                        )
                        StatBadge(
                            label = "Captures",
                            value = "${profile?.captures ?: 0}",
                            accent = LudoRed
                        )
                        StatBadge(
                            label = "Matches",
                            value = "${profile?.gamesPlayed ?: 0}",
                            accent = LudoBlue
                        )
                    }
                }
            }

            // Hero Artwork + Primary Play CTA
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalCardElevated),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ludo_hero_banner_1797595218806),
                            contentDescription = "Ludo Royale game board preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, RoyalNavyDark.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ready to Roll?",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "2, 3 or 4 players • Real Ludo rules",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoyalGold
                                )
                            }
                            Button(
                                onClick = onPlayVsAi,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGold,
                                    contentColor = RoyalNavyDark
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_play_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Game Mode Cards
            item {
                Text(
                    text = "Choose Game Mode",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalCream
                )
            }

            item {
                GameModeCard(
                    title = "Vs Smart Computer AI",
                    subtitle = "Challenge tactical AI bots in 2, 3, or 4 player matches",
                    icon = Icons.Default.SmartToy,
                    accentColor = LudoGreen,
                    testTag = "mode_vs_ai_card",
                    onClick = onPlayVsAi
                )
            }

            item {
                GameModeCard(
                    title = "Pass & Play (Same Device)",
                    subtitle = "Play with 2 to 4 friends together on one phone",
                    icon = Icons.Default.Groups,
                    accentColor = LudoYellow,
                    testTag = "mode_pass_and_play_card",
                    onClick = onPlayPassAndPlay
                )
            }

            item {
                GameModeCard(
                    title = "Online Private Rooms",
                    subtitle = "Create a private 6-character room code or join friends live",
                    icon = Icons.Default.Public,
                    accentColor = LudoBlue,
                    testTag = "mode_online_card",
                    onClick = onOpenOnlineLobby
                )
            }

            if (activeRooms.isNotEmpty()) {
                item {
                    Text(
                        text = "Your Active Online Rooms",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold
                    )
                }
                items(activeRooms, key = { it.roomCode }) { room ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalCardSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, LudoBlue.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .clickable { onRejoinRoom(room) }
                            .testTag("active_room_${room.roomCode}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Room ${room.roomCode} • ${room.status}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "${room.memberUids.size}/${room.maxPlayers} joined • ${room.lastActionText}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoyalTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Rejoin room",
                                tint = RoyalGold
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = RoyalTextMuted
        )
    }
}

@Composable
private fun GameModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.2f))
                    .border(1.5.dp, accentColor, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoyalTextMuted
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open $title",
                tint = RoyalGold
            )
        }
    }
}
