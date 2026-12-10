package com.priorizedev.brizza.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun parseHexToComposeColor(hex: String): Color {
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(android.graphics.Color.parseColor("#$clean"))
            8 -> Color(android.graphics.Color.parseColor("#$clean"))
            else -> Color(0xFF0189FB)
        }
    } catch (e: Exception) {
        Color(0xFF0189FB)
    }
}

data class PaletteColorItem(
    val name: String,
    val hex: String,
    val category: String, // "Azuis", "Verdes", "Vermelhos", "Especiais"
    val description: String
)

@Composable
fun ModernColorPicker(
    selectedColorHex: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // 14 cores exclusivas solicitadas pelo usuário:
    // 3 tons de vermelho, 3 tons de azul, 3 tons de verde, mais cinza, preto, roxo, amarelo forte, laranja
    val allPaletteColors = remember {
        listOf(
            // 3 tons de azul
            PaletteColorItem("Azul Marinho", "#1E3A8A", "Azuis", "Clássico & Corporativo"),
            PaletteColorItem("Azul Royal", "#2563EB", "Azuis", "Moderno & Vibrante"),
            PaletteColorItem("Azul Celeste", "#0284C7", "Azuis", "Ar-Condicionado & Refrescante"),

            // 3 tons de verde
            PaletteColorItem("Verde Floresta", "#166534", "Verdes", "Sólido & Tradicional"),
            PaletteColorItem("Verde Esmeralda", "#059669", "Verdes", "Elegante & Equilibrado"),
            PaletteColorItem("Verde Menta", "#22C55E", "Verdes", "Ecológico & Dinâmico"),

            // 3 tons de vermelho
            PaletteColorItem("Vermelho Bordô", "#991B1B", "Vermelhos", "Executivo & Sério"),
            PaletteColorItem("Vermelho Vivo", "#DC2626", "Vermelhos", "Impactante & Enérgico"),
            PaletteColorItem("Vermelho Coral", "#EF4444", "Vermelhos", "Acolhedor & Quente"),

            // Laranja & Amarelo Forte & Roxo & Preto & Cinza
            PaletteColorItem("Laranja Âmbar", "#EA580C", "Especiais", "Criativo & Amigável"),
            PaletteColorItem("Amarelo Forte", "#EAB308", "Especiais", "Atenção & Destaque"),
            PaletteColorItem("Roxo Imperial", "#7C3AED", "Especiais", "Sofisticado & Exclusivo"),
            PaletteColorItem("Cinza Grafite", "#475569", "Especiais", "Minimalista & Neutro"),
            PaletteColorItem("Preto Profundo", "#0F172A", "Especiais", "Premium & Imponente")
        )
    }

    val categories = remember { listOf("Todas", "Azuis", "Verdes", "Vermelhos", "Especiais") }
    var selectedCategory by remember { mutableStateOf("Todas") }

    val filteredColors = remember(selectedCategory) {
        if (selectedCategory == "Todas") allPaletteColors
        else allPaletteColors.filter { it.category == selectedCategory }
    }

    val activeColorItem = allPaletteColors.firstOrNull { it.hex.equals(selectedColorHex, ignoreCase = true) }
        ?: allPaletteColors[2] // Default Azul Celeste
    val activeComposeColor = parseHexToComposeColor(selectedColorHex)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // CARD DE DESTAQUE: Mostra a cor ativa de forma elegante
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Círculo com efeito de brilho suave
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .shadow(6.dp, CircleShape, spotColor = activeComposeColor)
                                .clip(CircleShape)
                                .background(activeComposeColor)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column {
                            Text(
                                text = activeColorItem.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = activeColorItem.description,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Selo de Cor Selecionada
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = activeComposeColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, activeComposeColor)
                    ) {
                        Text(
                            text = "COR DA EMPRESA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = activeComposeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // CHIPS DE FILTRO DE CATEGORIAS
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { cat ->
                val isCatSelected = selectedCategory == cat
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCatSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (isCatSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.clickable { selectedCategory = cat }
                ) {
                    Text(
                        text = cat,
                        fontSize = 11.5.sp,
                        fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCatSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // GRADE ELEGANTE DE CORES (2 por linha ou cartões elegantes)
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val chunkedColors = filteredColors.chunked(2)
            chunkedColors.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val isSelected = selectedColorHex.equals(item.hex, ignoreCase = true)
                        val color = parseHexToComposeColor(item.hex)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) color.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) color else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            ),
                            shadowElevation = if (isSelected) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onColorSelected(item.hex) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Bolha de cor com borda e check
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.1f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selecionada",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = item.category,
                                        fontSize = 10.sp,
                                        color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Se a linha tiver apenas 1 item, preenche o espaço
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
