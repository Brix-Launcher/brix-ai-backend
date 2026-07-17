package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import com.example.data.database.ConversationEntity
import com.example.data.database.MessageEntity
import com.example.data.database.ProjectEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.screens.BrixLogo
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SidebarDrawerContent(
    viewModel: ChatViewModel,
    onClose: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToAuth: () -> Unit
) {
    val conversations by viewModel.conversations.collectAsState()
    val activeChatId by viewModel.currentConversationId.collectAsState()
    val activeChat by viewModel.currentConversation.collectAsState()

    val projects by viewModel.projects.collectAsState()
    val selectedProjectId by viewModel.selectedProjectId.collectAsState()

    val memories by viewModel.memories.collectAsState()
    val memoryEnabled by viewModel.memoryEnabled.collectAsState()

    val userProfile by viewModel.userProfile.collectAsState()

    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var projectDesc by remember { mutableStateOf("") }
    var projectInst by remember { mutableStateOf("") }

    var showCreateMemoryDialog by remember { mutableStateOf(false) }
    var memoryText by remember { mutableStateOf("") }

    var searchChatQuery by remember { mutableStateOf("") }

    val filteredChats = remember(conversations, searchChatQuery) {
        if (searchChatQuery.isBlank()) conversations else {
            conversations.filter { it.title.contains(searchChatQuery, ignoreCase = true) }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxHeight()
            .width(280.dp)
            .background(MainBackground)
            .testTag("sidebar_drawer")
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 12.dp)
        ) {
            // App Identity Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrixLogo(size = 28.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Brix AI",
                            color = PrimaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "by Finix Studios",
                            color = MutedText,
                            fontSize = 10.sp
                        )
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close Drawer", tint = SecondaryText)
                }
            }

            Divider(color = BrixBorderColor, modifier = Modifier.padding(vertical = 8.dp))

            // New Chat Button
            Button(
                onClick = {
                    viewModel.startNewChat()
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryButton, contentColor = PrimaryButtonText),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(44.dp)
                    .testTag("new_chat_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Chat")
                Spacer(modifier = Modifier.width(8.dp))
                Text("New Conversation", fontWeight = FontWeight.SemiBold)
            }

            // Search Bar
            OutlinedTextField(
                value = searchChatQuery,
                onValueChange = { searchChatQuery = it },
                placeholder = { Text("Search conversations...", color = MutedText, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = MutedText, modifier = Modifier.size(16.dp)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MainBackground,
                    unfocusedContainerColor = MainBackground,
                    focusedBorderColor = BrixBorderColor,
                    unfocusedBorderColor = BrixBorderColor,
                    focusedTextColor = PrimaryText,
                    unfocusedTextColor = PrimaryText
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(48.dp)
            )

            // Scrollable Side Content
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                // Section: Projects
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROJECTS",
                            color = MutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showCreateProjectDialog = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Create Project", tint = SecondaryText, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                // Standard "Global (No Project)" Chip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selectedProjectId == null) ElevatedSurface else Color.Transparent)
                            .clickable { viewModel.selectProject(null) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Public,
                            contentDescription = "Global Context",
                            tint = if (selectedProjectId == null) PrimaryText else SecondaryText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Global Workspace",
                            color = if (selectedProjectId == null) PrimaryText else SecondaryText,
                            fontSize = 13.sp,
                            fontWeight = if (selectedProjectId == null) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }

                items(projects) { proj ->
                    val isSel = selectedProjectId == proj.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) ElevatedSurface else Color.Transparent)
                            .clickable { viewModel.selectProject(proj.id) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = "Project",
                                tint = if (isSel) PrimaryText else SecondaryText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = proj.name,
                                color = if (isSel) PrimaryText else SecondaryText,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                        IconButton(
                            onClick = { viewModel.deleteProject(proj.id) },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Project", tint = MutedText, modifier = Modifier.size(12.dp))
                        }
                    }
                }

                // Section: Recent Chats Header
                item {
                    Text(
                        text = "RECENT CONVERSATIONS",
                        color = MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 6.dp)
                    )
                }

                // List of Chats
                if (filteredChats.isEmpty()) {
                    item {
                        Text(
                            text = "No chats found",
                            color = MutedText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    // Pin Group
                    val pinned = filteredChats.filter { it.isPinned }
                    val unpinned = filteredChats.filter { !it.isPinned }

                    if (pinned.isNotEmpty()) {
                        items(pinned) { chat ->
                            ChatListItem(
                                chat = chat,
                                isSelected = activeChatId == chat.id,
                                viewModel = viewModel,
                                onSelect = {
                                    viewModel.selectConversation(chat.id)
                                    onClose()
                                }
                            )
                        }
                    }

                    items(unpinned) { chat ->
                        ChatListItem(
                            chat = chat,
                            isSelected = activeChatId == chat.id,
                            viewModel = viewModel,
                            onSelect = {
                                viewModel.selectConversation(chat.id)
                                onClose()
                            }
                        )
                    }
                }

                // Section: Saved Personal Memory
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SAVED MEMORIES",
                            color = MutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showCreateMemoryDialog = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Memory", tint = SecondaryText, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                items(memories) { mem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mem.content,
                            color = SecondaryText,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = { viewModel.deleteMemory(mem.id) },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Memory", tint = MutedText, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }

            // Sidebar Footer Control Center
            Divider(color = BrixBorderColor, modifier = Modifier.padding(vertical = 4.dp))

            // User Account Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ElevatedSurface)
                    .clickable { onNavigateToAuth() }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(BrixBorderColor)
                        .wrapContentSize(Alignment.Center)
                ) {
                    Icon(Icons.Default.Person, contentDescription = "User", tint = PrimaryText, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile.name,
                        color = PrimaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (userProfile.isSignedIn) "Premium ${userProfile.plan}" else "Guest Mode",
                        color = SuccessColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                IconButton(onClick = { onNavigateToLibrary() }) {
                    Icon(Icons.Default.LibraryBooks, contentDescription = "Library", tint = SecondaryText)
                }
                IconButton(onClick = { onNavigateToSettings() }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SecondaryText)
                }
            }
        }

        // Sleek Vertical Divider
        Divider(
            color = BrixBorderColor,
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
        )
    }

    // --- Dialogs ---
    if (showCreateProjectDialog) {
        AlertDialog(
            onDismissRequest = { showCreateProjectDialog = false },
            containerColor = ElevatedSurface,
            title = { Text("Create Project", color = PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it },
                        label = { Text("Project Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                            focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                        )
                    )
                    OutlinedTextField(
                        value = projectDesc,
                        onValueChange = { projectDesc = it },
                        label = { Text("Description") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                            focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                        )
                    )
                    OutlinedTextField(
                        value = projectInst,
                        onValueChange = { projectInst = it },
                        label = { Text("System Instructions") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                            focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (projectName.isNotBlank()) {
                            viewModel.createProject(projectName, projectDesc, projectInst)
                            projectName = ""
                            projectDesc = ""
                            projectInst = ""
                            showCreateProjectDialog = false
                        }
                    }
                ) {
                    Text("Create", color = PrimaryButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProjectDialog = false }) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        )
    }

    if (showCreateMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showCreateMemoryDialog = false },
            containerColor = ElevatedSurface,
            title = { Text("Add Personal Preference", color = PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = memoryText,
                    onValueChange = { memoryText = it },
                    placeholder = { Text("e.g., Prefers Kotlin for code explanations") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                        focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (memoryText.isNotBlank()) {
                            viewModel.addMemory(memoryText)
                            memoryText = ""
                            showCreateMemoryDialog = false
                        }
                    }
                ) {
                    Text("Save", color = PrimaryButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateMemoryDialog = false }) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        )
    }
}

@Composable
fun ChatListItem(
    chat: ConversationEntity,
    isSelected: Boolean,
    viewModel: ChatViewModel,
    onSelect: () -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTitle by remember { mutableStateOf(chat.title) }
    var showActionMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) ElevatedSurface else Color.Transparent)
            .clickable { onSelect() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (chat.isPinned) Icons.Default.PushPin else Icons.Default.ChatBubbleOutline,
                contentDescription = "Chat",
                tint = if (isSelected) PrimaryText else SecondaryText,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = chat.title,
                color = if (isSelected) PrimaryText else SecondaryText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Actions: Large, accessible single overflow menu instead of 4 tiny cluttered items
        Box {
            IconButton(
                onClick = { showActionMenu = true },
                modifier = Modifier.size(36.dp).testTag("chat_actions_button")
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Actions",
                    tint = if (isSelected) PrimaryText else SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = showActionMenu,
                onDismissRequest = { showActionMenu = false },
                modifier = Modifier.background(ElevatedSurface)
            ) {
                DropdownMenuItem(
                    text = { Text(if (chat.isPinned) "Unpin Chat" else "Pin Chat", color = PrimaryText, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = if (chat.isPinned) SuccessColor else SecondaryText, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        viewModel.togglePinConversation(chat.id)
                        showActionMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Rename", color = PrimaryText, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showRenameDialog = true
                        showActionMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Archive", color = PrimaryText, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        viewModel.archiveConversation(chat.id)
                        showActionMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = ErrorColor, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorColor, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        viewModel.deleteConversation(chat.id)
                        showActionMenu = false
                    }
                )
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = ElevatedSurface,
            title = { Text("Rename Chat", color = PrimaryText) },
            text = {
                OutlinedTextField(
                    value = renameTitle,
                    onValueChange = { renameTitle = it },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                        focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameTitle.isNotBlank()) {
                            viewModel.renameConversation(chat.id, renameTitle)
                            showRenameDialog = false
                        }
                    }
                ) {
                    Text("Save", color = PrimaryButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        )
    }
}

@Composable
fun ThinkingPulseIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "ThinkingPulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(PrimaryText.copy(alpha = alpha))
        )
        Text(
            text = "Brix is formulating a response...",
            color = SecondaryText.copy(alpha = alpha),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private data class BrixDisplayedMessage(
    val visibleText: String,
    val imageUri: String?,
    val imageName: String?,
    val hasImage: Boolean
)
private fun parseBrixDisplayedMessage(
    raw: String,
    isUser: Boolean
): BrixDisplayedMessage {
    if (!isUser || !raw.contains("[[BRIX_IMAGE_START]]")) {
        return BrixDisplayedMessage(
            visibleText = raw,
            imageUri = null,
            imageName = null,
            hasImage = false
        )
    }
    val imageBlock = Regex(
        """\[\[BRIX_IMAGE_START]](.*?)\[\[BRIX_IMAGE_END]]""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    ).find(raw)?.groupValues?.getOrNull(1).orEmpty()
    val imageUri = Regex(
        """(?m)^URI=(.*)$"""
    ).find(imageBlock)?.groupValues?.getOrNull(1)?.trim()
        ?.takeIf { it.isNotBlank() }
    val imageName = Regex(
        """(?m)^NAME=(.*)$"""
    ).find(imageBlock)?.groupValues?.getOrNull(1)?.trim()
        ?.takeIf { it.isNotBlank() }
    val visibleText = Regex(
        """\[\[BRIX_USER_TEXT_START]](.*?)\[\[BRIX_USER_TEXT_END]]""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    ).find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    return BrixDisplayedMessage(
        visibleText = visibleText,
        imageUri = imageUri,
        imageName = imageName,
        hasImage = true
    )
}@Composable
fun MessageBubble(
    message: MessageEntity,
    viewModel: ChatViewModel,
    allMessages: List<MessageEntity>,
    onEditTrigger: (String, String) -> Unit,
    fontSizeMode: String
) {
    val isUser = message.role == "user"
    val displayedMessage = remember(message.content, isUser) {
        parseBrixDisplayedMessage(message.content, isUser)
    }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    // Find siblings for branching
    val siblings = remember(allMessages, message) {
        allMessages.filter { it.parentId == message.parentId && it.conversationId == message.conversationId && it.role == message.role }
    }
    val currentBranchIndex = siblings.indexOf(message)

    var isEditing by remember { mutableStateOf(false) }
    var editContent by remember(message.id, message.content) { mutableStateOf(if (isUser) displayedMessage.visibleText else message.content) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = if (isUser) {
                Modifier
                    .fillMaxWidth(0.9f)
                    .align(Alignment.End)
                    .padding(start = 48.dp)
            } else {
                Modifier.fillMaxWidth()
            },
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
        ) {
            Column(
                modifier = if (isUser) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(SecondaryBackground)
                        .border(1.dp, SecondaryBorderColor, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                }
            ) {
                // Content Body (Editing or Markdown)
                if (isEditing) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicTextField(
                            value = editContent,
                            onValueChange = { editContent = it },
                            textStyle = TextStyle(color = PrimaryText, fontSize = 14.sp),
                            cursorBrush = SolidColor(PrimaryText),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MainBackground, RoundedCornerShape(4.dp))
                                .border(1.dp, BrixBorderColor, RoundedCornerShape(4.dp))
                                .padding(8.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (editContent.isNotBlank() && editContent != displayedMessage.visibleText) {
                                        onEditTrigger(message.id, editContent)
                                        isEditing = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryButton, contentColor = PrimaryButtonText),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Submit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { isEditing = false },
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryText),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Cancel", fontSize = 11.sp)
                            }
                        }
                    }
                } else {
                    if (!isUser && message.content.isEmpty()) {
                        ThinkingPulseIndicator()
                    } else {
                        if (isUser && displayedMessage.hasImage) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!displayedMessage.imageUri.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(
                                                min = 120.dp,
                                                max = 220.dp
                                            )
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black)
                                            .border(
                                                1.dp,
                                                BrixBorderColor,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                try {
                                                    val imageUri = Uri.parse(
                                                        displayedMessage.imageUri
                                                    )
                                                    val openIntent =
                                                        android.content.Intent(
                                                            android.content.Intent.ACTION_VIEW
                                                        ).apply {
                                                            setDataAndType(
                                                                imageUri,
                                                                "image/*"
                                                            )
                                                            addFlags(
                                                                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                            )
                                                        }
                                                    context.startActivity(
                                                        android.content.Intent.createChooser(
                                                            openIntent,
                                                            "Open image"
                                                        )
                                                    )
                                                } catch (_: Exception) {
                                                    Toast.makeText(
                                                        context,
                                                        "Image open nahi ho saki",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = displayedMessage.imageUri,
                                            contentDescription =
                                                displayedMessage.imageName
                                                    ?: "Uploaded image",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(
                                                    min = 120.dp,
                                                    max = 220.dp
                                                )
                                                .padding(4.dp),
                                            contentScale =
                                                androidx.compose.ui.layout.ContentScale.Fit
                                        )
                                    }
                                }
                                if (displayedMessage.visibleText.isNotBlank()) {
                                    MarkdownText(
                                        text = displayedMessage.visibleText,
                                        fontSizeMode = fontSizeMode
                                    )
                                }
                            }
                        } else {
                            MarkdownText(
                                text = message.content,
                                fontSizeMode = fontSizeMode
                            )
                        }
                    }
                }

                // Footer (branch indices, rating, copy, regenerate, TTS)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Side: Switchers and Model Tag
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Sibling switcher
                        if (siblings.size > 1) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val prevIndex = if (currentBranchIndex > 0) currentBranchIndex - 1 else siblings.size - 1
                                        viewModel.switchBranch(siblings[prevIndex].id)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Prev", tint = SecondaryText, modifier = Modifier.size(12.dp))
                                }
                                Text(
                                    text = "${currentBranchIndex + 1}/${siblings.size}",
                                    color = MutedText,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                IconButton(
                                    onClick = {
                                        val nextIndex = if (currentBranchIndex < siblings.size - 1) currentBranchIndex + 1 else 0
                                        viewModel.switchBranch(siblings[nextIndex].id)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, "Next", tint = SecondaryText, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        
                        // Model identification label (for assistant responses only)
                        if (!isUser) {
                            val modelLabel = message.model ?: "Brix AI"
                            Text(
                                text = modelLabel,
                                color = MutedText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    // Right Side: Action Buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isUser) {
                            // Thumb Feedback
                            IconButton(
                                onClick = { viewModel.rateMessage(message.id, true) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ThumbUp,
                                    contentDescription = "Like",
                                    tint = if (message.isLiked) SuccessColor else MutedText,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.rateMessage(message.id, false) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ThumbDown,
                                    contentDescription = "Dislike",
                                    tint = if (message.isDisliked) ErrorColor else MutedText,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            // TTS Speak Out
                            IconButton(
                                onClick = { viewModel.readAloud(message.content) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.VolumeUp, "Read Aloud", tint = MutedText, modifier = Modifier.size(13.dp))
                            }
                            // Regenerate Response
                            IconButton(
                                onClick = { viewModel.regenerateMessage(message.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Refresh, "Regenerate", tint = MutedText, modifier = Modifier.size(13.dp))
                            }
                        }

                        // Copy Message Button (Common to both User & Assistant)
                        IconButton(
                            onClick = {
                                val clip = ClipData.newPlainText("Brix Message", if (isUser) displayedMessage.visibleText else message.content)
                                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, "Copy", tint = MutedText, modifier = Modifier.size(13.dp))
                        }

                        // Edit Button (User messages only)
                        if (isUser) {
                            IconButton(
                                onClick = { isEditing = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Edit, "Edit", tint = MutedText, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun createTempImageUri(context: Context): Uri {
    val cacheDir = context.cacheDir
    val tempFile = File.createTempFile("camera_capture_", ".jpg", cacheDir)
    return FileProvider.getUriForFile(
        context,
        "com.example.fileprovider",
        tempFile
    )
}

@Composable
fun AttachmentOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(ElevatedSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryText, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = SecondaryText, fontSize = 11.sp)
        }
    }
}

data class ChatModeItem(
    val name: String,
    val labelName: String,
    val icon: ImageVector,
    val description: String,
    val badge: String? = null
)

@Composable
fun PremiumModePickerModal(
    currentMode: String,
    onModeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = listOf(
        ChatModeItem(
            name = "Auto",
            labelName = "Auto-Routing Mode",
            icon = Icons.Default.Psychology,
            description = "Seamlessly switches between high-performance intelligence pathways for balanced response speed and depth.",
            badge = "Active"
        ),
        ChatModeItem(
            name = "Fast",
            labelName = "Fast Response",
            icon = Icons.Default.Speed,
            description = "Optimized for lightning-quick execution of basic queries, syntax lookups, and direct translations."
        ),
        ChatModeItem(
            name = "Reasoning",
            labelName = "Reasoning Engine",
            icon = Icons.Default.Science,
            description = "Runs advanced multi-step deduction, chain-of-thought analysis, and complex mathematical verification.",
            badge = "Preview"
        ),
        ChatModeItem(
            name = "Coding",
            labelName = "Coding & Syntax",
            icon = Icons.Default.Code,
            description = "Structured specifically for software engineering, design patterns, algorithmic optimizations, and precise debugging."
        ),
        ChatModeItem(
            name = "Research",
            labelName = "Deep Research",
            icon = Icons.Default.Explore,
            description = "Performs autonomous, multi-turn information gathering across news, web indexes, and deep historical archives.",
            badge = "Agent"
        ),
        ChatModeItem(
            name = "Creative",
            labelName = "Creative Synthesis",
            icon = Icons.Default.AutoAwesome,
            description = "Infuses expressive vocabulary, nuanced narratives, and rich metaphorical structures into prose."
        ),
        ChatModeItem(
            name = "Offline Basic Mode",
            labelName = "Offline Basic Mode",
            icon = Icons.Default.WifiOff,
            description = "Processes inputs locally using direct local rules. Ideal for basic text operations when network connection is limited."
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            var isVisible by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                isVisible = true
            }

            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 350, easing = EaseOutCubic)
                ) + fadeIn(animationSpec = tween(350)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 300, easing = EaseOutCubic)
                ) + fadeOut(animationSpec = tween(300))
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SecondaryBackground),
                    border = BorderStroke(1.dp, SecondaryBorderColor),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 600.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp, 4.dp)
                                .clip(CircleShape)
                                .background(BrixBorderColor)
                                .align(Alignment.CenterHorizontally)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "SELECT AI INTELLIGENCE MODE",
                            color = MutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            items(modes) { modeItem ->
                                val isSelected = currentMode == modeItem.name
                                val itemBorderColor = if (isSelected) SuccessColor else BrixBorderColor
                                val itemBgColor = if (isSelected) ElevatedSurface else Color.Transparent

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(itemBgColor)
                                        .border(1.dp, itemBorderColor, RoundedCornerShape(8.dp))
                                        .clickable {
                                            onModeSelected(modeItem.name)
                                            onDismiss()
                                        }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) SuccessColor.copy(alpha = 0.1f) else ElevatedSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = modeItem.icon,
                                            contentDescription = null,
                                            tint = if (isSelected) SuccessColor else SecondaryText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = modeItem.labelName,
                                                color = PrimaryText,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (modeItem.badge != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isSelected) SuccessColor.copy(alpha = 0.2f) else BrixBorderColor)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = modeItem.badge.uppercase(),
                                                        color = if (isSelected) SuccessColor else SecondaryText,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = modeItem.description,
                                            color = SecondaryText,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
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
}

@Composable
fun PromptComposer(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    var composerText by remember { mutableStateOf("") }
    val isGenerating by viewModel.isGenerating.collectAsState()
    val attachments by viewModel.attachments.collectAsState()
    val selectedMode by viewModel.selectedMode.collectAsState()
    val recordingState by viewModel.voiceRecordingState.collectAsState()

    var showModeDropdown by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val modes = listOf("Auto", "Fast", "Reasoning", "Coding", "Research", "Creative", "Offline Basic Mode")

    // Launchers for choosing different files
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.processAndAttachFile(context, uri, "document")
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.processAndAttachFile(context, uri, "image")
        }
    }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.processAndAttachFile(context, uri, "audio")
        }
    }

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempCameraUri?.let { uri ->
                viewModel.processAndAttachFile(context, uri, "camera")
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.triggerVoiceInput(context) { transcribed ->
                composerText = transcribed
            }
        } else {
            Toast.makeText(context, "Microphone permission is required for voice input", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ElevatedSurface)
            .border(1.dp, BrixBorderColor, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        // Attachment badging list with processing states and error indicators
        if (attachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                attachments.forEach { file ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (file.status == "Error") ErrorColor.copy(alpha = 0.1f) else SecondaryBackground)
                            .border(1.dp, if (file.status == "Error") ErrorColor else BrixBorderColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (file.status == "Error") Icons.Default.Error else Icons.Default.AttachFile,
                            contentDescription = "Attached",
                            tint = if (file.status == "Error") ErrorColor else SecondaryText,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = file.name,
                                color = if (file.status == "Error") ErrorColor else PrimaryText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (file.status == "Error" && file.statusMessage != null) {
                                Text(
                                    text = file.statusMessage,
                                    color = ErrorColor,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            } else if (file.status == "Uploading") {
                                Text(
                                    text = "Analyzing content...",
                                    color = SuccessColor,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { viewModel.removeAttachment(file.id) },
                            modifier = Modifier.size(14.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = ErrorColor, modifier = Modifier.size(10.dp))
                        }
                    }
                }
            }
        }

        // Active text area
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Attachment action triggers the custom bottom options sheet
            IconButton(
                onClick = { showAttachmentSheet = true },
                modifier = Modifier.testTag("attach_file_button")
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = "Attach File", tint = SecondaryText)
            }

            IconButton(
                onClick = { showAttachmentSheet = true }
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = "Camera Upload", tint = SecondaryText)
            }

            // Expanding Composer
            BasicTextField(
                value = composerText,
                onValueChange = { composerText = it },
                textStyle = TextStyle(color = PrimaryText, fontSize = 14.sp),
                cursorBrush = SolidColor(PrimaryText),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .testTag("prompt_composer_input"),
                decorationBox = { innerTextField ->
                    if (composerText.isEmpty()) {
                        Text(
                            text = if (recordingState == "Recording") "Listening..." else "What can I help you with?",
                            color = MutedText,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Default
                )
            )

            // Dynamic Action (Send / Stop)
            if (isGenerating) {
                IconButton(
                    onClick = { viewModel.stopGeneration() },
                    modifier = Modifier
                        .testTag("stop_generation_button")
                        .clip(CircleShape)
                        .background(ErrorColor)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop", tint = PrimaryText)
                }
            } else {
                IconButton(
                    onClick = {
                        val hasErrors = attachments.any { it.status == "Error" }
                        if (hasErrors) {
                            Toast.makeText(context, "Please remove invalid attachments before sending", Toast.LENGTH_SHORT).show()
                            return@IconButton
                        }
                        if (composerText.isNotBlank() || attachments.isNotEmpty()) {
                            if (selectedMode == "Research") {
                                viewModel.runDeepResearch(composerText)
                            } else {
                                viewModel.sendMessage(composerText)
                            }
                            composerText = ""
                            // Keyboard Auto-hide
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    },
                    enabled = composerText.isNotBlank() || attachments.isNotEmpty(),
                    modifier = Modifier
                        .testTag("send_button")
                        .clip(CircleShape)
                        .background(if (composerText.isNotBlank() || attachments.isNotEmpty()) PrimaryButton else BrixBorderColor)
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Send",
                        tint = if (composerText.isNotBlank() || attachments.isNotEmpty()) PrimaryButtonText else MutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Custom Bottom Option Sheet Dialog for choosing attachment source
        if (showAttachmentSheet) {
            Dialog(
                onDismissRequest = { showAttachmentSheet = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { showAttachmentSheet = false }
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .background(MainBackground)
                            .border(1.dp, BrixBorderColor, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp)
                            .clickable(enabled = false) {}
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Attach Content", color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { showAttachmentSheet = false }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = SecondaryText, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        AttachmentOptionRow(
                            icon = Icons.Default.PhotoCamera,
                            title = "Camera Capture",
                            subtitle = "Take a photo directly with camera",
                            onClick = {
                                showAttachmentSheet = false
                                try {
                                    val uri = createTempImageUri(context)
                                    tempCameraUri = uri
                                    cameraLauncher.launch(uri)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not open camera", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        
                        Divider(color = BrixBorderColor, modifier = Modifier.padding(vertical = 4.dp))
                        
                        AttachmentOptionRow(
                            icon = Icons.Default.Image,
                            title = "Gallery",
                            subtitle = "Pick from device media library",
                            onClick = {
                                showAttachmentSheet = false
                                galleryLauncher.launch(arrayOf("image/*"))
                            }
                        )
                        
                        Divider(color = BrixBorderColor, modifier = Modifier.padding(vertical = 4.dp))
                        
                        AttachmentOptionRow(
                            icon = Icons.Default.Description,
                            title = "Document",
                            subtitle = "Attach PDF, TXT, MD, JSON, etc.",
                            onClick = {
                                showAttachmentSheet = false
                                documentLauncher.launch("*/*")
                            }
                        )
                        
                        Divider(color = BrixBorderColor, modifier = Modifier.padding(vertical = 4.dp))
                        
                        AttachmentOptionRow(
                            icon = Icons.Default.AudioFile,
                            title = "Audio",
                            subtitle = "Upload audio clip",
                            onClick = {
                                showAttachmentSheet = false
                                audioLauncher.launch("audio/*")
                            }
                        )
                    }
                }
            }
        }

        // Sub-bar tools selector (Mode picker, voice recorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode Select Button
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SecondaryBackground)
                        .clickable { showModeDropdown = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = "Mode", tint = SecondaryText, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(selectedMode, color = PrimaryText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand", tint = SecondaryText, modifier = Modifier.size(14.dp))
                }

                if (showModeDropdown) {
                    PremiumModePickerModal(
                        currentMode = selectedMode,
                        onModeSelected = { m ->
                            viewModel.updateMode(m)
                        },
                        onDismiss = { showModeDropdown = false }
                    )
                }
            }

            // Voice Speech Simulation Waveform Button
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (recordingState != "Idle") {
                    Text(
                        text = recordingState,
                        color = SuccessColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    // Animated Simulated Waveform
                    WaveformAnimation()
                }

                IconButton(
                    onClick = {
                        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.RECORD_AUDIO
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                        if (hasPermission) {
                            viewModel.triggerVoiceInput(context) { transcribed ->
                                composerText = transcribed
                            }
                        } else {
                            micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.size(28.dp).testTag("mic_input_button")
                ) {
                    Icon(
                        imageVector = if (recordingState == "Recording") Icons.Default.StopCircle else Icons.Default.Mic,
                        contentDescription = "Voice Input",
                        tint = if (recordingState == "Recording") ErrorColor else SecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WaveformAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "Waveform")
    val scale1 by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(400, easing = LinearEasing), repeatMode = RepeatMode.Reverse), label = "Bar1"
    )
    val scale2 by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(animation = tween(500, easing = LinearEasing), repeatMode = RepeatMode.Reverse), label = "Bar2"
    )
    val scale3 by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(animation = tween(350, easing = LinearEasing), repeatMode = RepeatMode.Reverse), label = "Bar3"
    )

    Row(
        modifier = Modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(2.dp).fillMaxHeight(scale1).background(SuccessColor, RoundedCornerShape(1.dp)))
        Box(modifier = Modifier.width(2.dp).fillMaxHeight(scale2).background(SuccessColor, RoundedCornerShape(1.dp)))
        Box(modifier = Modifier.width(2.dp).fillMaxHeight(scale3).background(SuccessColor, RoundedCornerShape(1.dp)))
    }
}

@Composable
fun TypingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "Typing")
    
    val d1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 0, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse), label = "Dot1Alpha"
    )
    val d2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 150, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse), label = "Dot2Alpha"
    )
    val d3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 300, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse), label = "Dot3Alpha"
    )

    val d1Scale by infiniteTransition.animateFloat(
        initialValue = 0.8f, targetValue = 1.2f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 0, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse), label = "Dot1Scale"
    )
    val d2Scale by infiniteTransition.animateFloat(
        initialValue = 0.8f, targetValue = 1.2f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 150, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse), label = "Dot2Scale"
    )
    val d3Scale by infiniteTransition.animateFloat(
        initialValue = 0.8f, targetValue = 1.2f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 300, easing = EaseInOutSine), repeatMode = RepeatMode.Reverse), label = "Dot3Scale"
    )

    Row(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SecondaryBackground)
            .border(1.dp, BrixBorderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Brix is thinking",
            color = SecondaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer(scaleX = d1Scale, scaleY = d1Scale)
                .clip(CircleShape)
                .background(PrimaryText.copy(alpha = d1Alpha))
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer(scaleX = d2Scale, scaleY = d2Scale)
                .clip(CircleShape)
                .background(PrimaryText.copy(alpha = d2Alpha))
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer(scaleX = d3Scale, scaleY = d3Scale)
                .clip(CircleShape)
                .background(PrimaryText.copy(alpha = d3Alpha))
        )
    }
}









