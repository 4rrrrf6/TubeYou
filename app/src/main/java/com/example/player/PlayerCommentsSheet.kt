package com.example.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.YouTubeComment
import com.example.ui.TubeYouCard

enum class CommentSortMode(val label: String) {
  TOP("Principales"),
  NEWEST("Más recientes"),
}

internal fun parseCompactCount(raw: String): Long {
  val clean = raw.trim().lowercase().replace(" ", "").replace("\u00a0", "")
  if (clean.isBlank()) return 0L
  val multiplier =
      when {
        clean.endsWith("m") -> 1_000_000.0
        clean.endsWith("k") || clean.endsWith("mil") -> 1_000.0
        else -> 1.0
      }
  val numericPart =
      clean
          .replace("mil", "")
          .replace("m", "")
          .replace("k", "")
          .replace(",", ".")
          .filter { it.isDigit() || it == '.' }
  val base = numericPart.toDoubleOrNull() ?: return 0L
  return (base * multiplier).toLong()
}

private fun formatAdjustedCount(baseText: String, delta: Int): String {
  if (delta == 0) return baseText
  val parsed = parseCompactCount(baseText)
  if (baseText.isBlank()) return if (delta > 0) "$delta" else ""
  if (parsed >= 10_000) return baseText // keep compact formatting (e.g., 14 K) crisp
  val next = (parsed + delta).coerceAtLeast(0)
  return if (next == 0L) "" else next.toString()
}

@Composable
fun CommentsPreviewCard(
    comments: List<YouTubeComment>,
    commentsLoading: Boolean,
    userDisplayName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val topComment = comments.firstOrNull()
  TubeYouCard(
      modifier = modifier.fillMaxWidth().clickable(onClick = onClick).testTag("player_comments_preview_card"),
  ) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
              "Comentarios",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
          )
          if (comments.isNotEmpty()) {
            Text(
                "${comments.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(
            Icons.Default.UnfoldMore,
            contentDescription = "Abrir comentarios",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
      }

      if (commentsLoading && topComment == null) {
        Text(
            "Cargando comentarios...",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else if (topComment != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CommentAvatar(
              name = topComment.authorName,
              avatarUrl = topComment.authorAvatarUrl,
              sizeDp = 28,
          )
          Text(
              text = topComment.text,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
          )
        }
      } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CommentAvatar(name = userDisplayName, avatarUrl = "", sizeDp = 28)
          Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
              modifier = Modifier.weight(1f),
          ) {
            Text(
                "Añade un comentario...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerCommentsBottomSheet(
    videoId: String,
    comments: List<YouTubeComment>,
    commentsLoading: Boolean,
    userDisplayName: String,
    onAddComment: (videoId: String, text: String) -> Unit,
    onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
  var sortMode by remember { mutableStateOf(CommentSortMode.TOP) }
  var draft by remember(videoId) { mutableStateOf("") }
  val likedIds = remember(videoId) { mutableStateMapOf<String, Boolean>() }
  val dislikedIds = remember(videoId) { mutableStateMapOf<String, Boolean>() }

  val sortedComments =
      remember(comments, sortMode) {
        when (sortMode) {
          CommentSortMode.TOP ->
              comments.sortedWith(
                  compareByDescending<YouTubeComment> { it.id.startsWith("local_") }
                      .thenByDescending { parseCompactCount(it.likeCountText) }
              )
          CommentSortMode.NEWEST ->
              comments.sortedWith(
                  compareByDescending<YouTubeComment> { it.id.startsWith("local_") }
                      .thenBy { recencyBucket(it.publishedAtText) }
              )
        }
      }

  ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = sheetState,
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding(),
    ) {
      // Header matching original YouTube
      Row(
          modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
              "Comentarios",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
          )
          Text(
              "${comments.size}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Cerrar comentarios")
        }
      }

      // Sort Chips (Principales / Más recientes)
      Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CommentSortMode.entries.forEach { mode ->
          FilterChip(
              selected = sortMode == mode,
              onClick = { sortMode = mode },
              label = { Text(mode.label) },
              shape = CircleShape,
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Scrollable Comments List
      if (commentsLoading && sortedComments.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(200.dp),
            contentAlignment = Alignment.Center,
        ) {
          Text(
              "Cargando comentarios de YouTube...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else if (sortedComments.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(200.dp).padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
          Text(
              "Aún no hay comentarios públicos. ¡Escribe el primero abajo!",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).height(420.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
          items(sortedComments, key = { it.id }) { comment ->
            val isLiked = likedIds[comment.id] == true
            val isDisliked = dislikedIds[comment.id] == true
            YouTubeCommentItem(
                comment = comment,
                isLiked = isLiked,
                isDisliked = isDisliked,
                onToggleLike = {
                  val next = !isLiked
                  likedIds[comment.id] = next
                  if (next) dislikedIds[comment.id] = false
                },
                onToggleDislike = {
                  val next = !isDisliked
                  dislikedIds[comment.id] = next
                  if (next) likedIds[comment.id] = false
                },
                onReply = {
                  val handle = comment.authorName.trim()
                  val prefix = if (handle.startsWith("@")) "$handle " else "@$handle "
                  if (!draft.startsWith(prefix)) {
                    draft = prefix
                  }
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Pinned bottom composer bar
      Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CommentAvatar(name = userDisplayName, avatarUrl = "", sizeDp = 34)
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = { Text("Añade un comentario...") },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.weight(1f).testTag("comments_sheet_input"),
        )
        IconButton(
            onClick = {
              if (draft.isNotBlank()) {
                onAddComment(videoId, draft.trim())
                draft = ""
                sortMode = CommentSortMode.NEWEST
              }
            },
            enabled = draft.isNotBlank(),
            modifier = Modifier.testTag("comments_sheet_send"),
        ) {
          Icon(
              Icons.AutoMirrored.Filled.Send,
              contentDescription = "Enviar comentario",
              tint =
                  if (draft.isNotBlank()) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun YouTubeCommentItem(
    comment: YouTubeComment,
    isLiked: Boolean,
    isDisliked: Boolean,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onReply: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val likeCountDisplay = remember(comment.likeCountText, isLiked) {
    formatAdjustedCount(comment.likeCountText, if (isLiked) 1 else 0)
  }

  Row(
      modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
  ) {
    CommentAvatar(
        name = comment.authorName,
        avatarUrl = comment.authorAvatarUrl,
        sizeDp = 34,
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
            text = comment.authorName.ifBlank { "@usuario" },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (comment.publishedAtText.isNotBlank()) {
          Text(
              text = "• ${comment.publishedAtText}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
              maxLines = 1,
          )
        }
      }

      Text(
          text = comment.text,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
      )

      Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onToggleLike)
                    .padding(end = 6.dp),
        ) {
          IconButton(onClick = onToggleLike) {
            Icon(
                imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                contentDescription = "Me gusta comentario",
                tint =
                    if (isLiked) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
          }
          if (likeCountDisplay.isNotBlank()) {
            Text(
                text = likeCountDisplay,
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (isLiked) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(onClick = onToggleDislike) {
          Icon(
              imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
              contentDescription = "No me gusta comentario",
              tint =
                  if (isDisliked) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
          )
        }
        TextButton(onClick = onReply) {
          Text(
              "Responder",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun CommentAvatar(
    name: String,
    avatarUrl: String,
    sizeDp: Int,
) {
  if (avatarUrl.isNotBlank()) {
    AsyncImage(
        model = avatarUrl,
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(sizeDp.dp).clip(CircleShape),
    )
  } else {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
        modifier = Modifier.size(sizeDp.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
            text = name.removePrefix("@").trim().firstOrNull()?.uppercase() ?: "U",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }
  }
}

private fun recencyBucket(publishedAtText: String): Int {
  val t = publishedAtText.lowercase()
  val num = t.filter { it.isDigit() }.toIntOrNull() ?: 99
  return when {
    t.contains("ahora") || t.contains("justo") -> 0
    t.contains("seg") || t.contains("sec") -> 10 + num
    t.contains("min") -> 100 + num
    t.contains("hora") || t.contains("hour") -> 1_000 + num
    t.contains("día") || t.contains("dia") || t.contains("day") -> 10_000 + num
    t.contains("sem") || t.contains("week") -> 100_000 + num
    t.contains("mes") || t.contains("month") -> 1_000_000 + num
    t.contains("año") || t.contains("ano") || t.contains("year") -> 10_000_000 + num
    else -> 50_000_000
  }
}
