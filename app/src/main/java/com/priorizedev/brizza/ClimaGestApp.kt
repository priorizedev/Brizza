package com.priorizedev.brizza

import android.app.Application
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import com.priorizedev.brizza.data.db.AppDatabase
import com.priorizedev.brizza.data.repository.AppRepository

class ClimaGestApp : Application() {
    
    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "climagest_database"
        )
        .addCallback(object : androidx.room.RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("PRAGMA foreign_keys = ON;")
            }
        })
        .addMigrations(
            object : androidx.room.migration.Migration(45, 46) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(46, 47) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(47, 48) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(48, 49) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(49, 50) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(50, 51) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(51, 52) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                    db.execSQL("DROP TABLE IF EXISTS `pmoc_logbook_entries`")
                    db.execSQL("DROP TABLE IF EXISTS `pmoc_equipamentos`")
                    db.execSQL("DROP TABLE IF EXISTS `pmoc_reports`")
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `pmoc_reports` (" +
                            "`id` TEXT NOT NULL, " +
                            "`numeroPmoc` TEXT NOT NULL, " +
                            "`clienteId` TEXT NOT NULL, " +
                            "`tecnicoId` TEXT NOT NULL, " +
                            "`dataGeracao` INTEGER NOT NULL, " +
                            "`mesRef` TEXT NOT NULL, " +
                            "`artTrt` TEXT NOT NULL, " +
                            "`assinaturaDigitalTecnico` TEXT NOT NULL, " +
                            "`assinaturaDigitalCliente` TEXT NOT NULL, " +
                            "`equipamentosSelecionadosIds` TEXT NOT NULL, " +
                            "`procedimentosOperacionaisJson` TEXT NOT NULL, " +
                            "`procedimentosEmergenciaisJson` TEXT NOT NULL, " +
                            "`usuarioEmail` TEXT NOT NULL, " +
                            "PRIMARY KEY(`id`), " +
                            "FOREIGN KEY(`clienteId`) REFERENCES `clientes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `pmoc_equipamentos` (" +
                            "`id` TEXT NOT NULL, " +
                            "`pmocId` TEXT NOT NULL, " +
                            "`numeroPmoc` TEXT NOT NULL, " +
                            "`equipamentoId` TEXT NOT NULL, " +
                            "`equipamentoTag` TEXT NOT NULL, " +
                            "`equipamentoNome` TEXT NOT NULL, " +
                            "`ambienteNome` TEXT NOT NULL, " +
                            "`rotinasJson` TEXT NOT NULL, " +
                            "`usuarioEmail` TEXT NOT NULL, " +
                            "PRIMARY KEY(`id`), " +
                            "FOREIGN KEY(`pmocId`) REFERENCES `pmoc_reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                    )
                }
            },
            object : androidx.room.migration.Migration(52, 53) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(53, 54) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(54, 55) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            },
            object : androidx.room.migration.Migration(55, 56) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    ensureSchemaUpToDate(db)
                }
            }
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    override fun onCreate() {
        super.onCreate()
        com.priorizedev.brizza.data.api.SupabaseSyncClient.initSessionStorage(this)
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val prefs = getSharedPreferences("climagest_prefs", MODE_PRIVATE)
                val stackSnippet = throwable.stackTraceToString().take(1500)
                val payload = org.json.JSONObject().apply {
                    put("categoria", "Crash do Aplicativo")
                    put("titulo", "Erro fatal: ${throwable.javaClass.simpleName}")
                    put(
                        "descricao",
                        "Thread: ${thread.name}\nMensagem: ${throwable.message ?: "Sem mensagem"}\n\n$stackSnippet"
                    )
                }.toString()
                prefs.edit().putString("pending_auto_crash_json", payload).commit()
            } catch (_: Exception) {
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun ensureSchemaUpToDate(db: SupportSQLiteDatabase) {
        if (tableExists(db, "clientes")) {
            if (!columnExists(db, "clientes", "favorito")) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN favorito INTEGER NOT NULL DEFAULT 0;")
            }
            if (!columnExists(db, "clientes", "observacoes")) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN observacoes TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "clientes", "cidade")) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN cidade TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "clientes", "uf")) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN uf TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "clientes", "acessoAtivo")) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN acessoAtivo INTEGER NOT NULL DEFAULT 0;")
            }
            if (!columnExists(db, "clientes", "emailAcesso")) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN emailAcesso TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "clientes", "dataCriacao")) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN dataCriacao INTEGER NOT NULL DEFAULT 0;")
            }
        }
        if (tableExists(db, "ambientes")) {
            if (!columnExists(db, "ambientes", "dataCriacao")) {
                db.execSQL("ALTER TABLE ambientes ADD COLUMN dataCriacao INTEGER NOT NULL DEFAULT 0;")
            }
        }
        if (tableExists(db, "pecas")) {
            if (!columnExists(db, "pecas", "quantidade")) {
                db.execSQL("ALTER TABLE pecas ADD COLUMN quantidade REAL NOT NULL DEFAULT 1.0;")
            }
            if (!columnExists(db, "pecas", "unidade")) {
                db.execSQL("ALTER TABLE pecas ADD COLUMN unidade TEXT NOT NULL DEFAULT 'UN';")
            }
        }
        if (tableExists(db, "ordens_servico")) {
            if (!columnExists(db, "ordens_servico", "atividadeEspecifica")) {
                db.execSQL("ALTER TABLE ordens_servico ADD COLUMN atividadeEspecifica TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "ordens_servico", "fotos")) {
                db.execSQL("ALTER TABLE ordens_servico ADD COLUMN fotos TEXT NOT NULL DEFAULT '';")
            }
        }
        if (tableExists(db, "equipamentos")) {
            if (!columnExists(db, "equipamentos", "qrCodeGerado")) {
                db.execSQL("ALTER TABLE equipamentos ADD COLUMN qrCodeGerado INTEGER NOT NULL DEFAULT 0;")
            }
            if (!columnExists(db, "equipamentos", "fotoEtiquetaInterna")) {
                db.execSQL("ALTER TABLE equipamentos ADD COLUMN fotoEtiquetaInterna TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "equipamentos", "fotoEtiquetaExterna")) {
                db.execSQL("ALTER TABLE equipamentos ADD COLUMN fotoEtiquetaExterna TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "equipamentos", "dataCriacao")) {
                db.execSQL("ALTER TABLE equipamentos ADD COLUMN dataCriacao INTEGER NOT NULL DEFAULT 0;")
            }
        }
        if (tableExists(db, "pmoc_reports")) {
            if (!columnExists(db, "pmoc_reports", "ultimaVisita")) {
                db.execSQL("ALTER TABLE pmoc_reports ADD COLUMN ultimaVisita TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "pmoc_reports", "totalVisitas")) {
                db.execSQL("ALTER TABLE pmoc_reports ADD COLUMN totalVisitas INTEGER NOT NULL DEFAULT 0;")
            }
            if (!columnExists(db, "pmoc_reports", "historicoVisitasJson")) {
                db.execSQL("ALTER TABLE pmoc_reports ADD COLUMN historicoVisitasJson TEXT NOT NULL DEFAULT '[]';")
            }
            if (!columnExists(db, "pmoc_reports", "tipoResponsabilidade")) {
                db.execSQL("ALTER TABLE pmoc_reports ADD COLUMN tipoResponsabilidade TEXT NOT NULL DEFAULT 'NENHUM';")
            }
            if (!columnExists(db, "pmoc_reports", "responsabilidadeTecnicaJson")) {
                db.execSQL("ALTER TABLE pmoc_reports ADD COLUMN responsabilidadeTecnicaJson TEXT NOT NULL DEFAULT '';")
            }
        }
        if (tableExists(db, "pmoc_equipamentos")) {
            if (!columnExists(db, "pmoc_equipamentos", "observacoes")) {
                db.execSQL("ALTER TABLE pmoc_equipamentos ADD COLUMN observacoes TEXT NOT NULL DEFAULT '';")
            }
            if (!columnExists(db, "pmoc_equipamentos", "ultimaVisita")) {
                db.execSQL("ALTER TABLE pmoc_equipamentos ADD COLUMN ultimaVisita TEXT NOT NULL DEFAULT '';")
            }
        }
        if (tableExists(db, "usuarios")) {
            val cols = getTableColumns(db, "usuarios")
            val expectedCols = setOf(
                "email", "nome", "usuarioId", "premiumAtivo", "planoAtivo",
                "isDarkMode", "dataRegistro", "ultimoAcesso", "planoManual",
                "customerId", "stripeSubscriptionId", "faturamentoData",
                "cartaoFinal", "cartaoBandeira", "assinaturaDigital",
                "tipoConta", "metodoPagamento", "jaFoiPremium"
            )
            if (cols != expectedCols) {
                val hasCamel = "assinaturaDigital" in cols
                val hasSnake = "assinatura_digital" in cols
                val assinaturaExpr = when {
                    hasCamel && hasSnake -> "COALESCE(NULLIF(assinaturaDigital, ''), assinatura_digital)"
                    hasCamel -> "assinaturaDigital"
                    hasSnake -> "assinatura_digital"
                    else -> "NULL"
                }
                fun colOrDefault(name: String, defaultExpr: String): String =
                    if (name in cols) "`$name`" else defaultExpr

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `usuarios_new` (" +
                        "`email` TEXT NOT NULL, `nome` TEXT NOT NULL, `usuarioId` TEXT NOT NULL, " +
                        "`premiumAtivo` INTEGER NOT NULL, `planoAtivo` TEXT NOT NULL, `isDarkMode` INTEGER NOT NULL, " +
                        "`dataRegistro` TEXT NOT NULL, `ultimoAcesso` TEXT, `planoManual` TEXT NOT NULL, " +
                        "`customerId` TEXT, `stripeSubscriptionId` TEXT, `faturamentoData` TEXT, " +
                        "`cartaoFinal` TEXT, `cartaoBandeira` TEXT, `assinaturaDigital` TEXT, " +
                        "`tipoConta` TEXT NOT NULL, `metodoPagamento` TEXT, `jaFoiPremium` INTEGER NOT NULL, PRIMARY KEY(`email`))"
                )
                db.execSQL(
                    "INSERT INTO `usuarios_new` (" +
                        "`email`, `nome`, `usuarioId`, `premiumAtivo`, `planoAtivo`, " +
                        "`isDarkMode`, `dataRegistro`, `ultimoAcesso`, `planoManual`, " +
                        "`customerId`, `stripeSubscriptionId`, `faturamentoData`, " +
                        "`cartaoFinal`, `cartaoBandeira`, `assinaturaDigital`, " +
                        "`tipoConta`, `metodoPagamento`, `jaFoiPremium`" +
                        ") SELECT " +
                        "${colOrDefault("email", "''")}, " +
                        "${colOrDefault("nome", "''")}, " +
                        "${colOrDefault("usuarioId", "''")}, " +
                        "${colOrDefault("premiumAtivo", "0")}, " +
                        "${colOrDefault("planoAtivo", "'FREE'")}, " +
                        "${colOrDefault("isDarkMode", "0")}, " +
                        "${colOrDefault("dataRegistro", "''")}, " +
                        "${colOrDefault("ultimoAcesso", "NULL")}, " +
                        "${colOrDefault("planoManual", "'FREE'")}, " +
                        "${colOrDefault("customerId", "NULL")}, " +
                        "${colOrDefault("stripeSubscriptionId", "NULL")}, " +
                        "${colOrDefault("faturamentoData", "NULL")}, " +
                        "${colOrDefault("cartaoFinal", "NULL")}, " +
                        "${colOrDefault("cartaoBandeira", "NULL")}, " +
                        "$assinaturaExpr, " +
                        "${colOrDefault("tipoConta", "'TECNICO'")}, " +
                        "${colOrDefault("metodoPagamento", "NULL")}, " +
                        "${colOrDefault("jaFoiPremium", "0")} " +
                        "FROM `usuarios`"
                )
                db.execSQL("DROP TABLE `usuarios`")
                db.execSQL("ALTER TABLE `usuarios_new` RENAME TO `usuarios`")
            }
        }
        if (tableExists(db, "tecnicos")) {
            val cols = getTableColumns(db, "tecnicos")
            val expectedCols = setOf(
                "id", "nome", "nomeCompleto", "cpf", "dataNascimento",
                "email", "telefone", "creaCft", "temCnh", "disponivelViagens",
                "obs", "status", "usuarioEmail", "assinaturaDigital"
            )
            if (cols != expectedCols) {
                val hasCamel = "assinaturaDigital" in cols
                val hasSnake = "assinatura_digital" in cols
                val assinaturaExpr = when {
                    hasCamel && hasSnake -> "COALESCE(NULLIF(assinaturaDigital, ''), NULLIF(assinatura_digital, ''), '')"
                    hasCamel -> "COALESCE(assinaturaDigital, '')"
                    hasSnake -> "COALESCE(assinatura_digital, '')"
                    else -> "''"
                }
                fun colOrDefault(name: String, defaultExpr: String): String =
                    if (name in cols) "`$name`" else defaultExpr

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tecnicos_new` (" +
                        "`id` TEXT NOT NULL, `nome` TEXT NOT NULL, `nomeCompleto` TEXT NOT NULL, " +
                        "`cpf` TEXT NOT NULL, `dataNascimento` TEXT NOT NULL, `email` TEXT NOT NULL, " +
                        "`telefone` TEXT NOT NULL, `creaCft` TEXT NOT NULL, `temCnh` INTEGER NOT NULL, " +
                        "`disponivelViagens` INTEGER NOT NULL, `obs` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                        "`usuarioEmail` TEXT NOT NULL, `assinaturaDigital` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO `tecnicos_new` (" +
                        "`id`, `nome`, `nomeCompleto`, `cpf`, `dataNascimento`, " +
                        "`email`, `telefone`, `creaCft`, `temCnh`, `disponivelViagens`, " +
                        "`obs`, `status`, `usuarioEmail`, `assinaturaDigital`" +
                        ") SELECT " +
                        "${colOrDefault("id", "''")}, " +
                        "${colOrDefault("nome", "''")}, " +
                        "${colOrDefault("nomeCompleto", "''")}, " +
                        "${colOrDefault("cpf", "''")}, " +
                        "${colOrDefault("dataNascimento", "''")}, " +
                        "${colOrDefault("email", "''")}, " +
                        "${colOrDefault("telefone", "''")}, " +
                        "${colOrDefault("creaCft", "''")}, " +
                        "${colOrDefault("temCnh", "0")}, " +
                        "${colOrDefault("disponivelViagens", "0")}, " +
                        "${colOrDefault("obs", "''")}, " +
                        "${colOrDefault("status", "''")}, " +
                        "${colOrDefault("usuarioEmail", "''")}, " +
                        "$assinaturaExpr " +
                        "FROM `tecnicos`"
                )
                db.execSQL("DROP TABLE `tecnicos`")
                db.execSQL("ALTER TABLE `tecnicos_new` RENAME TO `tecnicos`")
            }
        }
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS dias_bloqueados (
                data TEXT NOT NULL,
                usuarioEmail TEXT NOT NULL,
                motivo TEXT NOT NULL DEFAULT 'Bloqueado',
                criadoEm INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(data, usuarioEmail)
            );
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS relatorios_erros (
                id TEXT NOT NULL PRIMARY KEY,
                usuarioEmail TEXT NOT NULL DEFAULT '',
                usuarioNome TEXT NOT NULL DEFAULT '',
                tipoConta TEXT NOT NULL DEFAULT 'TECNICO',
                planoAtivo TEXT NOT NULL DEFAULT 'FREE',
                categoria TEXT NOT NULL DEFAULT 'Geral',
                titulo TEXT NOT NULL DEFAULT '',
                descricao TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'ABERTO',
                versaoApp TEXT NOT NULL DEFAULT '',
                dispositivo TEXT NOT NULL DEFAULT '',
                statusSincronizacao TEXT NOT NULL DEFAULT '',
                ultimoErroSync TEXT NOT NULL DEFAULT '',
                totalClientes INTEGER NOT NULL DEFAULT 0,
                totalTecnicos INTEGER NOT NULL DEFAULT 0,
                totalEquipamentos INTEGER NOT NULL DEFAULT 0,
                totalAmbientes INTEGER NOT NULL DEFAULT 0,
                totalOrdens INTEGER NOT NULL DEFAULT 0,
                resumoOrdens TEXT NOT NULL DEFAULT '',
                totalPmocs INTEGER NOT NULL DEFAULT 0,
                totalOrcamentos INTEGER NOT NULL DEFAULT 0,
                totalChamados INTEGER NOT NULL DEFAULT 0,
                logsAcoes TEXT NOT NULL DEFAULT '',
                dataFormatada TEXT NOT NULL DEFAULT '',
                dataCriacao INTEGER NOT NULL DEFAULT 0,
                automatico INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent()
        )
        if (tableExists(db, "relatorios_erros")) {
            if (!columnExists(db, "relatorios_erros", "automatico")) {
                db.execSQL("ALTER TABLE relatorios_erros ADD COLUMN automatico INTEGER NOT NULL DEFAULT 0;")
            }
        }
        if (tableExists(db, "laudos")) {
            val cols = getTableColumns(db, "laudos")
            val expectedCols = setOf(
                "id", "tipo", "numeroLaudo", "clienteId", "tecnicoId",
                "clienteNome", "tecnicoNome", "periodoInicio", "periodoFim",
                "dataEmissao", "dataCriacao", "status", "quantidadeEquipamentos",
                "clienteSnapshotJson", "tecnicoSnapshotJson", "ordensJson",
                "equipamentosJson", "produtosJson", "metodos", "observacoes",
                "recomendacoes", "design", "usuarioEmail",
                "assinaturaDigitalTecnico", "assinaturaDigitalCliente"
            )
            if (cols != expectedCols) {
                fun colOrDefault(name: String, defaultExpr: String): String =
                    if (name in cols) "`$name`" else defaultExpr

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `laudos_new` (" +
                        "`id` TEXT NOT NULL, `tipo` TEXT NOT NULL, `numeroLaudo` TEXT NOT NULL, " +
                        "`clienteId` TEXT NOT NULL, `tecnicoId` TEXT NOT NULL, `clienteNome` TEXT NOT NULL, " +
                        "`tecnicoNome` TEXT NOT NULL, `periodoInicio` TEXT NOT NULL, `periodoFim` TEXT NOT NULL, " +
                        "`dataEmissao` TEXT NOT NULL, `dataCriacao` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
                        "`quantidadeEquipamentos` INTEGER NOT NULL, `clienteSnapshotJson` TEXT NOT NULL, " +
                        "`tecnicoSnapshotJson` TEXT NOT NULL, `ordensJson` TEXT NOT NULL, " +
                        "`equipamentosJson` TEXT NOT NULL, `produtosJson` TEXT NOT NULL, `metodos` TEXT NOT NULL, " +
                        "`observacoes` TEXT NOT NULL, `recomendacoes` TEXT NOT NULL, `design` TEXT NOT NULL, " +
                        "`usuarioEmail` TEXT NOT NULL, `assinaturaDigitalTecnico` TEXT NOT NULL, " +
                        "`assinaturaDigitalCliente` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO `laudos_new` (" +
                        "`id`, `tipo`, `numeroLaudo`, `clienteId`, `tecnicoId`, `clienteNome`, " +
                        "`tecnicoNome`, `periodoInicio`, `periodoFim`, `dataEmissao`, `dataCriacao`, " +
                        "`status`, `quantidadeEquipamentos`, `clienteSnapshotJson`, `tecnicoSnapshotJson`, " +
                        "`ordensJson`, `equipamentosJson`, `produtosJson`, `metodos`, `observacoes`, " +
                        "`recomendacoes`, `design`, `usuarioEmail`, " +
                        "`assinaturaDigitalTecnico`, `assinaturaDigitalCliente`" +
                        ") SELECT " +
                        "${colOrDefault("id", "''")}, " +
                        "${colOrDefault("tipo", "'Higienização'")}, " +
                        "${colOrDefault("numeroLaudo", "''")}, " +
                        "${colOrDefault("clienteId", "''")}, " +
                        "${colOrDefault("tecnicoId", "''")}, " +
                        "${colOrDefault("clienteNome", "''")}, " +
                        "${colOrDefault("tecnicoNome", "''")}, " +
                        "${colOrDefault("periodoInicio", "''")}, " +
                        "${colOrDefault("periodoFim", "''")}, " +
                        "${colOrDefault("dataEmissao", "''")}, " +
                        "${colOrDefault("dataCriacao", "0")}, " +
                        "${colOrDefault("status", "'Emitido'")}, " +
                        "${colOrDefault("quantidadeEquipamentos", "0")}, " +
                        "${colOrDefault("clienteSnapshotJson", "'{}'")}, " +
                        "${colOrDefault("tecnicoSnapshotJson", "'{}'")}, " +
                        "${colOrDefault("ordensJson", "'[]'")}, " +
                        "${colOrDefault("equipamentosJson", "'[]'")}, " +
                        "${colOrDefault("produtosJson", "'[]'")}, " +
                        "${colOrDefault("metodos", "''")}, " +
                        "${colOrDefault("observacoes", "''")}, " +
                        "${colOrDefault("recomendacoes", "''")}, " +
                        "${colOrDefault("design", "'Personalizado'")}, " +
                        "${colOrDefault("usuarioEmail", "''")}, " +
                        "${colOrDefault("assinaturaDigitalTecnico", "''")}, " +
                        "${colOrDefault("assinaturaDigitalCliente", "''")} " +
                        "FROM `laudos`"
                )
                db.execSQL("DROP TABLE `laudos`")
                db.execSQL("ALTER TABLE `laudos_new` RENAME TO `laudos`")
            }
        }
    }

    private fun tableExists(db: SupportSQLiteDatabase, tableName: String): Boolean {
        return try {
            db.query(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
                arrayOf(tableName)
            ).use { it.moveToFirst() }
        } catch (_: Exception) {
            false
        }
    }

    private fun getTableColumns(db: SupportSQLiteDatabase, tableName: String): Set<String> {
        val columns = mutableSetOf<String>()
        try {
            db.query("PRAGMA table_info($tableName)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex != -1) {
                        columns.add(cursor.getString(nameIndex))
                    }
                }
            }
        } catch (_: Exception) {
        }
        return columns
    }

    private fun columnExists(db: SupportSQLiteDatabase, tableName: String, columnName: String): Boolean {
        return columnName in getTableColumns(db, tableName)
    }

    val repository: AppRepository by lazy {
        AppRepository(database)
    }
}
