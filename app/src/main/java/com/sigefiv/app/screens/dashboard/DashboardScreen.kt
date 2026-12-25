@file:OptIn(ExperimentalMaterial3Api::class)

package com.sigefiv.app.screens.dashboard

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.sigefiv.app.R
import com.sigefiv.app.data.SessionManager
import com.sigefiv.app.data.model.Movimiento
import com.sigefiv.app.data.model.PeriodoDashboard
import com.sigefiv.app.notifications.NotificacionEventBus
import com.sigefiv.app.ui.components.AppBottomBar
import com.sigefiv.app.ui.theme.AppSeason
import com.sigefiv.app.ui.theme.SeasonalTheme
import com.sigefiv.app.viewmodel.DashboardViewModel
import com.sigefiv.app.viewmodel.MovimientosViewModel
import java.util.Calendar
import java.util.Locale

private val PeruLocale = Locale("es", "PE")

private data class DashboardPalette(
    val brandDark: Color,
    val brandMedium: Color,
    val periodContainer: Color,
    val income: Color,
    val expense: Color,
    val border: Color
)

@Composable
private fun rememberDashboardPalette(darkTheme: Boolean): DashboardPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(darkTheme, scheme) {
        if (darkTheme) {
            DashboardPalette(
                brandDark = scheme.onBackground,
                brandMedium = Color(0xFF4ADE80),
                periodContainer = scheme.surfaceVariant.copy(alpha = 0.55f),
                income = Color(0xFF4ADE80),
                expense = Color(0xFFF87171),
                border = scheme.outlineVariant.copy(alpha = 0.35f)
            )
        } else {
            DashboardPalette(
                brandDark = Color(0xFF0F4C3A),
                brandMedium = Color(0xFF15803D),
                periodContainer = Color(0xFFF0FDF4),
                income = Color(0xFF16A34A),
                expense = Color(0xFFDC2626),
                border = scheme.outlineVariant.copy(alpha = 0.7f)
            )
        }
    }
}

private fun formatSoles(monto: Double): String =
    String.format(PeruLocale, "S/ %,.2f", monto)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun DashboardScreen(
    context: Context,
    dashboardViewModel: DashboardViewModel,
    movimientosViewModel: MovimientosViewModel,
    cargandoMovimientos: Boolean = false,
    protegerCapturas: Boolean = true,
    notificacionesNoLeidas: Int = 0,
    onNotificacionesClick: () -> Unit = {},
    onMovimientosClick: () -> Unit = {},
    onAsambleasClick: () -> Unit = {},
    onEmprendimientosClick: () -> Unit = {},
    onPeriodosClick: () -> Unit = {},
    onMiCuentaClick: () -> Unit = {},
    onSigiClick: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    darkTheme: Boolean = false,
    onThemeToggle: () -> Unit = {}
) {
    val palette = rememberDashboardPalette(darkTheme)
    val appContext = remember(context) { context.applicationContext }
    val sessionManager = remember(appContext) { SessionManager(appContext) }

    val nombreUsuario by sessionManager.nombre.collectAsState(initial = "Usuario")
    val seudonimo by sessionManager.seudonimo.collectAsState(initial = null)
    val permisos by sessionManager.permisos.collectAsState(initial = emptySet())

    val puedeUsarZoe = "zoe.llamada" in permisos
    // Ajusta el slug exacto al permiso que emita tu backend Laravel
    val puedeVerMovimientos = "movimientos.ver" in permisos

    val nombreMostrar = seudonimo?.trim()?.takeIf { it.isNotEmpty() }
        ?: nombreUsuario?.trim()?.takeIf { it.isNotEmpty() }
        ?: "Usuario"

    val periodo by dashboardViewModel.periodo.collectAsState()
    val movimientos by dashboardViewModel.movimientos.collectAsState()

    // Bloquea capturas y vista previa en apps recientes mientras se muestran montos
    DisposableEffect(context, protegerCapturas) {
        val window = context.findActivity()?.window
        if (protegerCapturas) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (protegerCapturas) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        dashboardViewModel.cargarDashboard()
    }

    LaunchedEffect(Unit) {
        NotificacionEventBus.movimientoActualizado.collect {
            dashboardViewModel.cargarDashboard()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "SIGEFIV",
                        color = palette.brandDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = "Abrir menú",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onThemeToggle) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (darkTheme) "Modo claro" else "Modo oscuro",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (puedeUsarZoe) {
                        IconButton(onClick = onSigiClick) {
                            Icon(
                                imageVector = Icons.Outlined.SmartToy,
                                contentDescription = "Zoe asistente",
                                tint = palette.brandMedium
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = onNotificacionesClick) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notificaciones",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (notificacionesNoLeidas > 0) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .offset(x = 7.dp, y = (-7).dp)
                                    .background(palette.expense, shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (notificacionesNoLeidas > 99) "99+" else notificacionesNoLeidas.toString(),
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            AppBottomBar(
                pantallaActual = "Inicio",
                onInicioClick = { /* Ya estás en inicio */ },
                onAsambleasClick = onAsambleasClick,
                onEmprendimientosClick = onEmprendimientosClick,
                onPeriodosClick = onPeriodosClick,
                onMiCuentaClick = onMiCuentaClick
            )
        }
    ) { innerPadding ->
        DashboardContenido(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            nombreUsuario = nombreMostrar,
            periodo = periodo,
            movimientos = movimientos,
            cargandoMovimientos = cargandoMovimientos,
            puedeVerMovimientos = puedeVerMovimientos,
            onMovimientosClick = onMovimientosClick,
            palette = palette,
            darkTheme = darkTheme
        )
    }
}

@Composable
private fun DashboardContenido(
    modifier: Modifier = Modifier,
    nombreUsuario: String,
    periodo: PeriodoDashboard?,
    movimientos: List<Movimiento>,
    cargandoMovimientos: Boolean,
    puedeVerMovimientos: Boolean,
    onMovimientosClick: () -> Unit,
    palette: DashboardPalette,
    darkTheme: Boolean
) {
    val scrollState = rememberScrollState()
    val temporada = remember { SeasonalTheme.getSeason() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val fondoRes = when (temporada) {
            AppSeason.FIESTAS_PATRIAS -> R.drawable.bandera_fiestas_patrias
            AppSeason.NAVIDAD -> R.drawable.fondo_navidad_dashboard
            else -> null
        }

        if (fondoRes != null) {
            Image(
                painter = painterResource(id = fondoRes),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                contentScale = ContentScale.FillWidth,
                alpha = 0.12f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val primerNombre = remember(nombreUsuario) {
                nombreUsuario
                    .trim()
                    .split("\\s+".toRegex())
                    .firstOrNull { it.isNotEmpty() }
                    ?.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(PeruLocale) else ch.toString()
                    }
                    ?: "Usuario"
            }

            val saludo = remember(primerNombre) {
                val hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                when {
                    hora < 12 -> "¡Buenos días, $primerNombre!"
                    hora < 18 -> "¡Buenas tardes, $primerNombre!"
                    else -> "¡Buenas noches, $primerNombre!"
                }
            }

            val fraseBienvenida = remember {
                listOf(
                    "Aquí tienes tu información actualizada",
                    "Tus finanzas y cuentas están al día",
                    "El balance del período está listo",
                    "Resumen de ingresos y egresos preparado",
                    "Panel listo con los últimos movimientos",
                    "Todo preparado para gestionar hoy"
                ).random()
            }

            Column {
                Text(
                    text = saludo,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = fraseBienvenida,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }

            SaldoCard(
                periodo = periodo,
                darkTheme = darkTheme
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResumenCard(
                    modifier = Modifier.weight(1f),
                    titulo = "Ingresos",
                    monto = formatSoles(periodo?.ingresos ?: 0.0),
                    icono = Icons.Outlined.ArrowUpward,
                    color = palette.income,
                    darkTheme = darkTheme
                )

                ResumenCard(
                    modifier = Modifier.weight(1f),
                    titulo = "Egresos",
                    monto = formatSoles(periodo?.egresos ?: 0.0),
                    icono = Icons.Outlined.ArrowDownward,
                    color = palette.expense,
                    darkTheme = darkTheme
                )
            }

            FiltroPeriodo(
                periodo = periodo,
                palette = palette
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Movimientos recientes",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (puedeVerMovimientos) {
                    Text(
                        text = "Ver todos",
                        color = palette.brandMedium,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onMovimientosClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            when {
                cargandoMovimientos -> {
                    EstadoMovimientosCard(
                        cargando = true,
                        titulo = "Actualizando movimientos...",
                        subtitulo = "Consultando el resumen del período actual",
                        palette = palette
                    )
                }

                movimientos.isEmpty() -> {
                    EstadoMovimientosCard(
                        cargando = false,
                        titulo = "Sin movimientos registrados",
                        subtitulo = "Los ingresos y egresos recientes aparecerán aquí.",
                        palette = palette
                    )
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        movimientos.forEach { movimiento ->
                            MovimientoItem(
                                movimiento = movimiento,
                                palette = palette
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SaldoCard(
    periodo: PeriodoDashboard?,
    darkTheme: Boolean
) {
    // Oculto por defecto para evitar exposición visual al abrir la app
    var saldoVisible by rememberSaveable { mutableStateOf(false) }

    val gradienteFondo = if (darkTheme) {
        Brush.linearGradient(colors = listOf(Color(0xFF064E3B), Color(0xFF0F766E)))
    } else {
        Brush.linearGradient(colors = listOf(Color(0xFF063A2B), Color(0xFF145E45)))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradienteFondo)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.06f), Color.Transparent),
                            radius = 400f
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SALDO DISPONIBLE",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { saldoVisible = !saldoVisible },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (saldoVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (saldoVisible) "Ocultar saldo" else "Mostrar saldo",
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    AnimatedContent(
                        targetState = saldoVisible,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "AnimacionSaldo"
                    ) { visible ->
                        val textoSaldo = if (visible) {
                            formatSoles(periodo?.saldo_final ?: 0.0)
                        } else {
                            "S/ ••••••"
                        }
                        Text(
                            text = textoSaldo,
                            color = Color.White,
                            fontSize = if (textoSaldo.length > 13) 22.sp else 27.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = periodo?.nombre ?: "Sin período",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumenCard(
    modifier: Modifier,
    titulo: String,
    monto: String,
    icono: ImageVector,
    color: Color,
    darkTheme: Boolean
) {
    val fondoCard = if (darkTheme) {
        MaterialTheme.colorScheme.surface
    } else {
        color.copy(alpha = 0.05f)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = fondoCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = if (darkTheme) {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    } else {
                        color.copy(alpha = 0.18f)
                    },
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(color.copy(alpha = 0.12f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = titulo,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = titulo,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = monto,
                    color = color,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FiltroPeriodo(
    periodo: PeriodoDashboard?,
    palette: DashboardPalette
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = palette.periodContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = palette.brandMedium.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = "Período actual",
                    tint = palette.brandMedium,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = "Período actual",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = periodo?.nombre ?: "Sin período",
                    color = palette.brandDark,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EstadoMovimientosCard(
    cargando: Boolean,
    titulo: String,
    subtitulo: String,
    palette: DashboardPalette
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp,
                    color = palette.brandMedium
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(palette.brandMedium.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = palette.brandMedium,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = titulo,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitulo,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MovimientoItem(
    movimiento: Movimiento,
    palette: DashboardPalette
) {
    val ingreso = movimiento.tipo.equals("Ingreso", ignoreCase = true)
    val accent = if (ingreso) palette.income else palette.expense

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (ingreso) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                    contentDescription = if (ingreso) "Ingreso" else "Egreso",
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movimiento.concepto.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(PeruLocale) else it.toString()
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = movimiento.fecha ?: "Sin fecha",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                    Text(
                        text = movimiento.categoria ?: "General",
                        color = palette.brandMedium,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = (if (ingreso) "+ " else "- ") + formatSoles(movimiento.monto),
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}