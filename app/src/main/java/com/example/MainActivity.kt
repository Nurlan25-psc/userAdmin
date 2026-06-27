package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.DeviceActionHandler
import com.example.viewmodel.AssistantViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
          ChatScreen(modifier = Modifier.padding(innerPadding))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
  modifier: Modifier = Modifier,
  viewModel: AssistantViewModel = viewModel()
) {
  val messages by viewModel.messages.collectAsState()
  val isLoading by viewModel.isLoading.collectAsState()
  val currentAction by viewModel.currentAction.collectAsState()
  
  var inputText by remember { mutableStateOf("") }
  
  val context = LocalContext.current
  val actionHandler = remember { DeviceActionHandler(context) }
  
  LaunchedEffect(currentAction) {
    currentAction?.let { action ->
      actionHandler.handleAction(action)
      viewModel.actionHandled()
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Custom Header to match "Aura Yerel Zeka" style
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "Aura Yerel Zeka",
          color = MaterialTheme.colorScheme.primary,
          fontSize = 24.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = (-0.5).sp
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .background(MaterialTheme.colorScheme.primary, CircleShape)
          )
          Text(
            text = "Çevrimdışı ve Güvenli",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
          )
        }
      }
      
      IconButton(
        onClick = { /* Settings action */ },
        modifier = Modifier
          .size(44.dp)
          .background(MaterialTheme.colorScheme.outline, CircleShape)
      ) {
        Icon(
          imageVector = Icons.Default.Settings,
          contentDescription = "Settings",
          tint = MaterialTheme.colorScheme.onBackground
        )
      }
    }
    
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .padding(horizontal = 24.dp),
      reverseLayout = false,
      contentPadding = PaddingValues(vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      items(messages) { message ->
        ChatBubble(message = message.text, isUser = message.isUser)
      }
      if (isLoading) {
        item {
          Box(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            contentAlignment = Alignment.CenterStart
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(24.dp),
              color = MaterialTheme.colorScheme.primary,
              strokeWidth = 2.dp
            )
          }
        }
      }
    }
    
    // Bottom Action Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp)
        .padding(bottom = 16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      TextField(
        value = inputText,
        onValueChange = { inputText = it },
        modifier = Modifier
          .weight(1f)
          .height(56.dp)
          .clip(CircleShape)
          .testTag("chat_input"),
        placeholder = { 
          Text(
            "Komut yazın...", 
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
          ) 
        },
        colors = TextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          focusedIndicatorColor = Color.Transparent,
          unfocusedIndicatorColor = Color.Transparent,
          disabledIndicatorColor = Color.Transparent,
          cursorColor = MaterialTheme.colorScheme.primary,
          focusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(
          onSend = {
            if (inputText.isNotBlank()) {
              viewModel.sendMessage(inputText)
              inputText = ""
            }
          }
        ),
        singleLine = true
      )
      
      Spacer(modifier = Modifier.width(16.dp))
      
      IconButton(
        onClick = {
          if (inputText.isNotBlank()) {
            viewModel.sendMessage(inputText)
            inputText = ""
          }
        },
        modifier = Modifier
          .size(56.dp)
          .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
          .testTag("send_button")
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = "Gönder",
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(24.dp)
        )
      }
    }
  }
}

@Composable
fun ChatBubble(message: String, isUser: Boolean) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
  ) {
    Box(
      modifier = Modifier
        .background(
          color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(24.dp)
        )
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .widthIn(max = 280.dp)
    ) {
      Text(
        text = message,
        color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        fontSize = 14.sp
      )
    }
  }
}
