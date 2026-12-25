package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppStrings
import com.example.data.ChatMessageEntity
import com.example.ui.AiChatState
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.PilotHeroGradientBox
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite

@Composable
fun PilotAiScreen(
    snapshot: BusinessUiSnapshot,
    chatState: AiChatState,
    onAsk: (String) -> Unit,
    onClearChat: () -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val suggested = remember(s.isArabic) {
        if (s.isArabic) {
            listOf(
                "هل مشروعي بيكسب فعلاً؟",
                "ما هي أكثر المنتجات تحقيقاً للربح؟",
                "لماذا انخفضت الأرباح هذا الشهر؟",
                "ما هي أكبر المصروفات؟",
                "هل يمكنني شراء معدات جديدة؟",
                "ما المنتجات التي يجب أن أزيد مخزونها؟",
                "كيف أقلل المصروفات؟",
                "ما هي الديون المستحقة لي؟",
                "هل أواجه مشكلة في التدفق النقدي؟"
            )
        } else {
            listOf(
                "Is my business truly profitable?",
                "Which products generate the highest profit?",
                "Why did profit change this month?",
                "What are my largest expenses?",
                "Can I afford new equipment?",
                "Which products need restocking?",
                "How can I reduce operating expenses?",
                "What customer debts are owed to me?",
                "Am I facing a cash flow problem?"
            )
        }
    }

    LaunchedEffect(snapshot.chatMessages.size, chatState) {
        val count = snapshot.chatMessages.size + if (chatState != AiChatState.Idle) 1 else 0
        if (count > 0) listState.animateScrollToItem(count)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Header banner
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            PilotHeroGradientBox {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_pilot_ai_badge) else null
                    AsyncImage(
                        model = R.drawable.img_pilot_ai_badge,
                        contentDescription = "PILOT AI",
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.pilotAiTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = PureWhite)
                        Text(s.pilotAiSubtitle, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.78f))
                    }
                    if (snapshot.chatMessages.isNotEmpty()) {
                        IconButton(onClick = onClearChat) {
                            Icon(Icons.Outlined.DeleteSweep, s.clearChat, tint = PureWhite)
                        }
                    }
                }
            }
        }

        // Chat Messages + Suggested Chips
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.suggestedQuestions, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggested.forEach { q ->
                            Surface(
                                onClick = { onAsk(q) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(q, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            items(snapshot.chatMessages, key = { it.id }) { msg ->
                ChatBubble(msg = msg)
            }

            when (chatState) {
                is AiChatState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CrimsonPrimary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(s.analyzingData, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                is AiChatState.Streaming -> {
                    item {
                        ChatBubble(
                            msg = ChatMessageEntity(
                                businessId = "",
                                role = "model",
                                content = chatState.partialText
                            )
                        )
                    }
                }
                is AiChatState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.lossBg,
                            border = BorderStroke(1.dp, colors.loss.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ErrorOutline, null, tint = colors.loss, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${s.aiErrorPrefix}${chatState.message}", style = MaterialTheme.typography.bodySmall, color = colors.loss)
                                }
                                val lastQ = snapshot.chatMessages.lastOrNull { it.role == "user" }?.content
                                if (lastQ != null) {
                                    Button(
                                        onClick = { onAsk(lastQ) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text(s.retry) }
                                }
                            }
                        }
                    }
                }
                AiChatState.Idle -> {}
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(s.askPlaceholder) },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("pilot_ai_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = {
                        if (input.isNotBlank() && chatState !is AiChatState.Loading) {
                            val q = input
                            input = ""
                            onAsk(q)
                        }
                    },
                    shape = CircleShape,
                    color = CrimsonPrimary,
                    modifier = Modifier.size(48.dp).testTag("pilot_ai_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.Send, s.askAi, tint = PureWhite, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessageEntity) {
    val isUser = msg.role == "user"
    val colors = PilotThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) NavyPrimary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = msg.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) PureWhite else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}
