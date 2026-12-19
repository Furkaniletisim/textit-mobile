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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccessoryStyle
import com.example.model.AvatarConfig
import com.example.model.AvatarPresets
import com.example.model.BrowStyle
import com.example.model.EyeStyle
import com.example.model.FaceShape
import com.example.model.HairStyle
import com.example.model.MouthStyle
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.parseHexColor
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBlueContainer
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SubtleBorder

private enum class BuilderCategory(val label: String) {
    SKIN("Skin"),
    FACE("Face"),
    HAIR("Hair"),
    EYES("Eyes"),
    BROWS("Brows"),
    MOUTH("Mouth"),
    GEAR("Gear"),
    OUTFIT("Outfit"),
    BG("Backdrop")
}

@Composable
fun AvatarBuilderScreen(
    initialConfig: AvatarConfig,
    onSave: (AvatarConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var draft by remember { mutableStateOf(initialConfig) }
    var category by remember { mutableStateOf(BuilderCategory.HAIR) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = InkPrimary)
            }
            Text("Avatar Studio", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
            IconButton(onClick = { draft = AvatarPresets.randomConfig() }) {
                Icon(Icons.Filled.Casino, "Randomize", tint = CyberBlue)
            }
        }

        // Large live preview
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AvatarArtwork(
                config = draft,
                circular = false,
                modifier = Modifier
                    .size(240.dp)
                    .border(2.dp, SubtleBorder, RoundedCornerShape(22.dp))
            )
        }

        // Editor panel
        Surface(
            color = DeepObsidian,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SubtleBorder, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
        ) {
            Column(
                modifier = Modifier.padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(BuilderCategory.entries) { cat ->
                        val active = cat == category
                        Surface(
                            color = if (active) CyberBlueContainer else CharcoalSurface,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .border(1.dp, if (active) CyberBlue else SubtleBorder, RoundedCornerShape(999.dp))
                                .clickable { category = cat }
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) CyberBlue else InkSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(92.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    when (category) {
                        BuilderCategory.SKIN -> SwatchRow(AvatarPresets.skinSwatches, draft.skinTone) { draft = draft.copy(skinTone = it) }
                        BuilderCategory.OUTFIT -> SwatchRow(AvatarPresets.outfitColors, draft.outfitColor) { draft = draft.copy(outfitColor = it) }
                        BuilderCategory.FACE -> ChipRow(FaceShape.entries, draft.faceShape, { it.label }) { draft = draft.copy(faceShape = it) }
                        BuilderCategory.HAIR -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ChipRow(HairStyle.entries, draft.hairStyle, { it.label }) { draft = draft.copy(hairStyle = it) }
                            SwatchRow(AvatarPresets.hairColors, draft.hairColor) { draft = draft.copy(hairColor = it) }
                        }
                        BuilderCategory.EYES -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ChipRow(EyeStyle.entries, draft.eyeStyle, { it.label }) { draft = draft.copy(eyeStyle = it) }
                            SwatchRow(AvatarPresets.eyeColors, draft.eyeColor) { draft = draft.copy(eyeColor = it) }
                        }
                        BuilderCategory.BROWS -> ChipRow(BrowStyle.entries, draft.browStyle, { it.label }) { draft = draft.copy(browStyle = it) }
                        BuilderCategory.MOUTH -> ChipRow(MouthStyle.entries, draft.mouthStyle, { it.label }) { draft = draft.copy(mouthStyle = it) }
                        BuilderCategory.GEAR -> ChipRow(AccessoryStyle.entries, draft.accessory, { it.label }) { draft = draft.copy(accessory = it) }
                        BuilderCategory.BG -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AvatarPresets.backdropPairs) { (s, e) ->
                                val active = draft.backgroundStart == s && draft.backgroundEnd == e
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(Brush.linearGradient(listOf(parseHexColor(s), parseHexColor(e))), CircleShape)
                                        .border(3.dp, if (active) CyberBlue else SubtleBorder, CircleShape)
                                        .clickable { draft = draft.copy(backgroundStart = s, backgroundEnd = e) }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onSave(draft) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(50.dp)
                        .testTag("save_avatar_button")
                ) {
                    Text("Save Avatar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SwatchRow(hexes: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(hexes) { hex ->
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(parseHexColor(hex), CircleShape)
                    .border(3.dp, if (selected.equals(hex, ignoreCase = true)) CyberBlue else Color.Transparent, CircleShape)
                    .clickable { onSelect(hex) }
            )
        }
    }
}

@Composable
private fun <T> ChipRow(itemsList: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(itemsList) { item ->
            val active = item == selected
            Surface(
                color = if (active) CyberBlue else CharcoalSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .border(1.dp, if (active) CyberBlue else SubtleBorder, RoundedCornerShape(12.dp))
                    .clickable { onSelect(item) }
            ) {
                Text(
                    text = label(item),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MatteBlack else InkPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}
