package com.priorizedev.brizza.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Paleta de Cores Unificada do Brizza (ClimaGest)
 * Esquema simplificado e padronizado em 6 famílias essenciais:
 * 1. Primária (Azul Brizza): Ações principais, destaques, botões e cabeçalhos.
 * 2. Sucesso (Verde Emerald): Concluído, Ativo, Regular, Aprovado.
 * 3. Alerta (Âmbar/Laranja): Aberta, Em Andamento, Pendências leves, Atenção.
 * 4. Perigo (Vermelho): Pendente, Inativo, Cancelado, Erro.
 * 5. Secundária/Categoria (Roxo/Ciano): Especialidades, tipos de serviço, tags.
 * 6. Neutros (Slate): Fundos, superfícies, cartões, divisores, bordas e textos.
 */

// --- 1. PRIMÁRIA (AZUL BRIZZA) ---
val AppPrimary = Color(0xFF0189FB)         // RGB(1, 137, 251) - Azul vibrante principal
val AppPrimaryLight = Color(0xFFEBF5FF)    // RGB(235, 245, 255) - Fundo de badges/chips e seleção
val AppPrimaryDeep = Color(0xFF003D70)     // RGB(0, 61, 112) - Texto de alto contraste sobre azul claro
val AppPrimaryDark = Color(0xFF35A2FF)     // RGB(53, 162, 255) - Azul suave para Dark Mode

// --- 2. SUCESSO (VERDE EMERALD) ---
val AppSuccess = Color(0xFF10B981)         // RGB(16, 185, 129) - Verde de status concluído/ativo
val AppSuccessLight = Color(0xFFECFDF5)    // RGB(236, 253, 245) - Container/fundo suave de sucesso
val AppSuccessDark = Color(0xFF047857)     // RGB(4, 120, 87) - Texto de alto contraste para status verde

// --- 3. ALERTA / EM ANDAMENTO (ÂMBAR) ---
val AppWarning = Color(0xFFF59E0B)         // RGB(245, 158, 11) - Amarelo/Âmbar para Aberta / Em Andamento
val AppWarningLight = Color(0xFFFEF3C7)    // RGB(254, 243, 199) - Container suave de alerta
val AppWarningDark = Color(0xFF92400E)     // RGB(146, 64, 14) - Texto de alto contraste para status âmbar
val AppWarningCalendar = Color(0xFFEAB308) // RGB(234, 179, 8) - Bolinha de alerta no calendário

// --- 4. PERIGO / PENDENTE (VERMELHO) ---
val AppDanger = Color(0xFFEF4444)          // RGB(239, 68, 68) - Vermelho para Pendente/Cancelado/Erro
val AppDangerLight = Color(0xFFFEE2E2)     // RGB(254, 226, 226) - Container suave de perigo
val AppDangerDark = Color(0xFF991B1B)      // RGB(153, 27, 27) - Texto de alto contraste para status vermelho

// --- 5. CATEGORIAS / TAGS ESPECIAIS ---
val AppPurple = Color(0xFF8B5CF6)          // RGB(139, 92, 246) - Roxo para tipos de OS e categorias
val AppPurpleLight = Color(0xFFF3E8FF)     // RGB(243, 232, 255) - Container suave para roxo
val AppInfo = Color(0xFF06B6D4)            // RGB(6, 182, 212) - Ciano para informações adicionais
val AppInfoLight = Color(0xFFE0F2FE)       // RGB(224, 242, 254) - Container suave ciano

// --- 6. NEUTROS CLAROS (LIGHT THEME) ---
val LightSlateBg = Color(0xFFF8FAFC)       // RGB(248, 250, 252) - Fundo de telas (Slate 50)
val LightSurface = Color(0xFFFFFFFF)       // RGB(255, 255, 255) - Fundo de cards, modais e containers
val LightBorder = Color(0xFFE2E8F0)        // RGB(226, 232, 240) - Bordas e divisores (Slate 200)
val LightBorderSubtle = Color(0xFFF1F5F9)  // RGB(241, 245, 249) - Divisores ultra-suaves (Slate 100)
val LightTextPrimary = Color(0xFF0F172A)   // RGB(15, 23, 42) - Títulos e textos de alta ênfase (Slate 900)
val LightTextSecondary = Color(0xFF64748B) // RGB(100, 116, 139) - Subtítulos e labels secundárias (Slate 500)
val LightTextTertiary = Color(0xFF94A3B8)  // RGB(148, 163, 184) - Placeholders e ícones discretos (Slate 400)

// --- 7. NEUTROS ESCUROS (DARK THEME) ---
val DarkSlateBg = Color(0xFF0B0F19)        // RGB(11, 15, 25) - Fundo geral do app escuro
val DarkSurface = Color(0xFF161E2E)        // RGB(22, 30, 46) - Fundo de cards e modais escuros
val DarkBorder = Color(0xFF243249)         // RGB(36, 50, 73) - Bordas e divisores escuros
val DarkTextPrimary = Color(0xFFFFFFFF)    // RGB(255, 255, 255) - Títulos claros no Dark
val DarkTextSecondary = Color(0xFF94A3B8)  // RGB(148, 163, 184) - Subtítulos no Dark

// --- ALIASES DE COMPATIBILIDADE ---
val SleekIndigo = AppPrimary
val SleekIndigoLight = AppPrimaryLight
val SleekIndigoDeep = AppPrimaryDeep
val SleekIndigoDark = AppPrimaryDark

val SleekEmerald = AppSuccess
val SleekEmeraldLight = AppSuccessLight
val SleekAmber = AppWarning
val SleekAmberLight = AppWarningLight

val SleekSlate950 = DarkSlateBg
val SleekSlate900 = LightTextPrimary
val SleekSlate800 = Color(0xFF1E293B)
val SleekSlate500 = LightTextSecondary
