package com.example.ui.screens.stories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.tr
import com.example.data.ai.StoryChapterData
import com.example.data.local.StoryEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientBannerChip
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber
import org.json.JSONArray

@Composable
fun StoriesScreen(
    stories: List<StoryEntity>,
    activeStory: StoryEntity?,
    isLoading: Boolean,
    errorMessage: String?,
    isSpeaking: Boolean,
    onSelectStory: (StoryEntity?) -> Unit,
    onCreateStory: (genre: String, topic: String) -> Unit,
    onContinueChoice: (StoryEntity, String) -> Unit,
    onDeleteStory: (StoryEntity) -> Unit,
    onSpeakChapter: (String) -> Unit,
    onStopSpeech: () -> Unit,
) {
    var selectedGenre by remember { mutableStateOf("adventure") }
    var topicInput by remember { mutableStateOf("") }

    val genres = listOf(
        Triple("adventure", "مغامرة", "Adventure"),
        Triple("mystery", "غموض لطيف", "Mystery"),
        Triple("fantasy", "خيال", "Fantasy"),
        Triple("historical", "تاريخي", "Historical"),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_stories_banner),
                contentDescription = tr("بانر الحكايات", "Stories Banner"),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, DeepNavy.copy(alpha = 0.88f)))),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            ) {
                Text(tr("عالم الحكايات التفاعلية", "Interactive Story World"), style = MaterialTheme.typography.headlineMedium)
                Text(
                    tr("اختار النوع ومشمش يحكي بصوته وأنت تقرر مصير القصة", "Pick a genre, hear narration, and choose what happens next"),
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan,
                )
            }
        }

        // Generator card
        if (activeStory == null) {
            GlassCard(glowColor = ElectricCyan) {
                Text(tr("ابدأ حكاية جديدة", "Start a New Story"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    genres.forEach { (key, ar, en) ->
                        FilterChip(
                            selected = selectedGenre == key,
                            onClick = { selectedGenre = key },
                            label = { Text(tr(ar, en)) },
                            modifier = Modifier.heightIn(min = 44.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text(tr("فكرة القصة (مثال: كنز تحت الأهرامات)", "Story idea (e.g. Treasure under pyramids)")) },
                    modifier = Modifier.fillMaxWidth().testTag("story_topic_input"),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val topic = topicInput.trim().ifBlank {
                            genres.firstOrNull { it.first == selectedGenre }?.second ?: "مغامرة مشوقة"
                        }
                        onCreateStory(selectedGenre, topic)
                        topicInput = ""
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepNavy),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("story_generate_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = DeepNavy)
                    } else {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("ألفلي القصة دلوقتي", "Generate Story"))
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = CoralRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }

            // Saved Stories List
            Text(tr("حكاياتك المحفوظة (${stories.size})", "Saved Stories (${stories.size})"), style = MaterialTheme.typography.titleMedium)
            if (stories.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.AutoStories,
                    title = tr("مفيش حكايات محفوظة لسه", "No saved stories yet"),
                    subtitle = tr("ابدأ أول حكاية ومشمش هيحفظ مكان وقوفك تلقائياً.", "Generate your first story and Mishmish saves progress automatically."),
                )
            } else {
                stories.forEach { st ->
                    GlassCard(
                        glowColor = VividPurple,
                        onClick = { onSelectStory(st) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(st.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${st.genre.uppercase()} • ${tr("الفصل ${st.currentChapterIndex + 1}", "Ch. ${st.currentChapterIndex + 1}")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                )
                            }
                            IconButton(onClick = { onDeleteStory(st) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = tr("حذف", "Delete"), tint = CoralRed)
                            }
                        }
                    }
                }
            }
        } else {
            // Active Story Reader
            val chapters = remember(activeStory.chaptersJson) { parseChapters(activeStory.chaptersJson) }
            val currentIdx = activeStory.currentChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
            val chapter = chapters.getOrNull(currentIdx)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = {
                        onStopSpeech()
                        onSelectStory(null)
                    },
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(tr("رجوع للقائمة", "All Stories"))
                }
                if (chapter != null) {
                    Button(
                        onClick = { if (isSpeaking) onStopSpeech() else onSpeakChapter(chapter.text) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isSpeaking) CoralRed else VividPurple),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("story_narrate_button"),
                    ) {
                        Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSpeaking) tr("إيقاف", "Stop") else tr("اقرأ بصوت مشمش", "Narrate"))
                    }
                }
            }

            if (chapter != null) {
                GlassCard(glowColor = ElectricCyan) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GradientBannerChip(
                            text = if (chapter.isFiction) tr("سرد خيالي", "Fiction") else tr("تاريخي", "Historical"),
                            accent = if (chapter.isFiction) VividPurple else MintEmerald,
                        )
                        Text(
                            tr("الفصل ${currentIdx + 1}/${chapters.size}", "Ch ${currentIdx + 1}/${chapters.size}"),
                            color = MutedSlate,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(chapter.title, style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    Spacer(Modifier.height(8.dp))
                    Text(chapter.text, style = MaterialTheme.typography.bodyLarge)

                    if (chapter.historicalFactNote.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MintEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    "${tr("حقيقة تاريخية موثقة: ", "Historical Fact: ")}${chapter.historicalFactNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MintEmerald,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    if (isLoading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElectricCyan)
                            Text(tr("بكتب الفصل الجاي...", "Writing next chapter..."), color = ElectricCyan)
                        }
                    } else if (chapter.choices.isNotEmpty()) {
                        Text(tr("إيه اللي يحصل بعد كده؟", "What happens next?"), style = MaterialTheme.typography.titleSmall, color = WarmAmber)
                        Spacer(Modifier.height(6.dp))
                        chapter.choices.forEach { ch ->
                            Surface(
                                onClick = { onContinueChoice(activeStory, ch) },
                                shape = RoundedCornerShape(14.dp),
                                color = DeepNavy,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(min = 48.dp),
                            ) {
                                Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.CenterStart) {
                                    Text(ch, style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                                }
                            }
                        }
                    } else {
                        Text(tr("نهاية الحكاية! محفوظة في مكتبتك.", "The End! Saved in your Library."), color = MintEmerald)
                    }
                    if (!errorMessage.isNullOrBlank()) {
                        Text(errorMessage, color = CoralRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

fun parseChapters(json: String): List<StoryChapterData> = runCatching {
    val arr = JSONArray(json)
    (0 until arr.length()).map { i ->
        val obj = arr.getJSONObject(i)
        val cArr = obj.optJSONArray("choices") ?: JSONArray()
        StoryChapterData(
            title = obj.optString("title"),
            text = obj.optString("text"),
            choices = (0 until cArr.length()).map { cArr.optString(it) },
            historicalFactNote = obj.optString("historicalFactNote"),
            isFiction = obj.optBoolean("isFiction", true),
        )
    }
}.getOrDefault(emptyList())
