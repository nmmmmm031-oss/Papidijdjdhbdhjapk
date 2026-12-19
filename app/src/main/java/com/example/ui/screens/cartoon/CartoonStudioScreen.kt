package com.example.ui.screens.cartoon

import android.content.Intent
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.tr
import com.example.data.local.CartoonProjectEntity
import com.example.data.local.CartoonSceneEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber

@Composable
fun CartoonStudioScreen(
    projects: List<CartoonProjectEntity>,
    activeProject: CartoonProjectEntity?,
    activeScenes: List<CartoonSceneEntity>,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectProject: (CartoonProjectEntity?) -> Unit,
    onCreateProject: (idea: String, characters: String, style: String) -> Unit,
    onDeleteProject: (CartoonProjectEntity) -> Unit,
) {
    val context = LocalContext.current
    var idea by remember { mutableStateOf("") }
    var characters by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("3D Pixar-inspired Sci-Fi") }

    val styles = listOf("3D Pixar-inspired Sci-Fi", "Anime Neon Cairo", "Classic 2D Cartoon", "Claymation Stop-Motion")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cartoon_banner),
                contentDescription = tr("ستوديو الكرتون", "Cartoon Studio"),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, DeepNavy.copy(alpha = 0.88f)))),
            )
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                Text(tr("ستوديو أفلام الكرتون", "Cartoon Movie Studio"), style = MaterialTheme.typography.headlineMedium)
                Text(
                    tr("سيناريو، حوار، ستوري بورد وبرومبتات صور متناسقة", "Scripts, dialogue, storyboards & consistent image prompts"),
                    style = MaterialTheme.typography.bodySmall,
                    color = VividPurple,
                )
            }
        }

        // Honest distinction between generated production assets vs rendered MP4 video
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = WarmAmber.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(18.dp))
                Text(
                    tr(
                        "الستوديو ينشئ خطط إنتاج كاملة (سيناريو + حوار + برومبتات صور ثابتة الشخصية) جاهزة للتصدير، وليس ملف فيديو MP4 مُرندر.",
                        "Studio creates export-ready production assets (scripts, dialogue & character-consistent prompts), not rendered MP4 video files.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmAmber,
                )
            }
        }

        if (activeProject == null) {
            GlassCard(glowColor = VividPurple) {
                Text(tr("فكرة فيلم جديد", "New Cartoon Idea"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    label = { Text(tr("اكتب فكرة الفيلم...", "Describe your story idea...")) },
                    modifier = Modifier.fillMaxWidth().testTag("cartoon_idea_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = characters,
                    onValueChange = { characters = it },
                    label = { Text(tr("وصف الشخصيات (اختياري)", "Characters description (optional)")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    styles.forEach { st ->
                        FilterChip(
                            selected = style == st,
                            onClick = { style = st },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 42.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (idea.isNotBlank()) {
                            onCreateProject(idea.trim(), characters.trim(), style)
                            idea = ""
                            characters = ""
                        }
                    },
                    enabled = !isLoading && idea.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = VividPurple, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cartoon_generate_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("أنشئ خطة الفيلم والمشاهد", "Generate Script & Storyboard"))
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = CoralRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }

            Text(tr("مشاريعك (${projects.size})", "Your Projects (${projects.size})"), style = MaterialTheme.typography.titleMedium)
            if (projects.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.MovieCreation,
                    title = tr("لسه مفيش مشاريع كرتون", "No cartoon projects yet"),
                    subtitle = tr("اكتب فكرتك وهعملك سيناريو وحوار وبرومبتات كل مشهد.", "Enter an idea to build a full 4-scene storyboard plan."),
                )
            } else {
                projects.forEach { p ->
                    GlassCard(glowColor = ElectricCyan, onClick = { onSelectProject(p) }, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title, style = MaterialTheme.typography.titleSmall)
                                Text(p.visualStyle, style = MaterialTheme.typography.labelSmall, color = VividPurple)
                            }
                            IconButton(onClick = { onDeleteProject(p) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = tr("حذف", "Delete"), tint = CoralRed)
                            }
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Button(onClick = { onSelectProject(null) }) { Text(tr("كل المشاريع", "All Projects")) }
                Button(
                    onClick = {
                        val export = buildString {
                            appendLine("# ${activeProject.title}")
                            appendLine("Style: ${activeProject.visualStyle}")
                            appendLine("Characters: ${activeProject.charactersSummary}\n")
                            activeScenes.forEach { s ->
                                appendLine("## Scene ${s.sceneNumber}: ${s.heading}")
                                appendLine("Shot: ${s.cameraShot}")
                                appendLine("Action: ${s.actionDescription}")
                                appendLine("Dialogue: ${s.dialogue}")
                                appendLine("Image Prompt: ${s.imagePrompt}\n")
                            }
                        }
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, activeProject.title)
                            putExtra(Intent.EXTRA_TEXT, export)
                        }
                        context.startActivity(Intent.createChooser(share, "Export Script"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepNavy),
                    modifier = Modifier.testTag("cartoon_export_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("تصدير السيناريو", "Export Script"))
                }
            }

            GlassCard(glowColor = ElectricCyan) {
                Text(activeProject.title, style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                Text(activeProject.visualStyle, style = MaterialTheme.typography.labelSmall, color = VividPurple)
                Spacer(Modifier.height(6.dp))
                Text("${tr("ثبات الشخصيات: ", "Character Lock: ")}${activeProject.charactersSummary}", style = MaterialTheme.typography.bodySmall)
            }

            activeScenes.forEach { scene ->
                GlassCard(glowColor = VividPurple) {
                    Text("${tr("مشهد", "Scene")} ${scene.sceneNumber}: ${scene.heading}", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    Text("${tr("زاوية الكاميرا: ", "Camera: ")}${scene.cameraShot}", style = MaterialTheme.typography.labelSmall, color = WarmAmber)
                    Spacer(Modifier.height(6.dp))
                    Text(scene.actionDescription, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = DeepNavy, modifier = Modifier.fillMaxWidth()) {
                        Text("${tr("الحوار:\n", "Dialogue:\n")}${scene.dialogue}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1F123A),
                        border = BorderStroke(1.dp, VividPurple.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Image Prompt:\n${scene.imagePrompt}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE9D5FF), modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}
