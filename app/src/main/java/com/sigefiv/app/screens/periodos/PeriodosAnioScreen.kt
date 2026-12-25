package com.sigefiv.app.screens.periodos

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sigefiv.app.data.model.Periodo
import com.sigefiv.app.ui.components.AppBottomBar
import com.sigefiv.app.viewmodel.PeriodosViewModel

private val ColorAbierto = Color(0xFF16A34A)
private val ColorCerrado = Color(0xFF64748B)

private val MesesDelAnio = listOf(
    1 to "Enero",
    2 to "Febrero",
    3 to "Marzo",
    4 to "Abril",
    5 to "Mayo",
    6 to "Junio",
    7 to "Julio",
    8 to "Agosto",
    9 to "Septiembre",
    10 to "Octubre",
    11 to "Noviembre",
    12 to "Diciembre"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodosAnioScreen(
    periodosViewModel: PeriodosViewModel,
    anio: Int,
    onBackClick: () -> Unit,
    onPeriodoClick: (Int) -> Unit,
    onInicioClick: () -> Unit,
    onAsambleasClick: () -> Unit,
    onEmprendimientosClick: () -> Unit,
    onPeriodosClick: () -> Unit,
    onMiCuentaClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val periodos by periodosViewModel.periodos.collectAsState()

    LaunchedEffect(Unit) {
        periodosViewModel.cargarPeriodos()
    }

    val periodosDelAnio = remember(periodos, anio) {
        periodos
            .filter { it.anio == anio }
            .associateBy { it.mes }
    }

    val totalMeses = MesesDelAnio.size
    val periodosRegistrados = periodosDelAnio.size
    val progresoEjercicio = (periodosRegistrados.toFloat() / totalMeses.toFloat()).coerceIn(0f, 1f)

    val periodoAbierto = remember(periodosDelAnio) {
        periodosDelAnio.values.firstOrNull {
            it.estado.equals("Abierto", ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Períodos $anio",
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Ejercicio fiscal y control mensual",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver",
                            tint = colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surface
                )
            )
        },
        bottomBar = {
            AppBottomBar(
                pantallaActual = "Periodos",
                onInicioClick = onInicioClick,
                onAsambleasClick = onAsambleasClick,
                onEmprendimientosClick = onEmprendimientosClick,
                onPeriodosClick = onPeriodosClick,
                onMiCuentaClick = onMiCuentaClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "resumen_ejercicio") {
                ResumenEjercicioCard(
                    anio = anio,
                    registrados = periodosRegistrados,
                    total = totalMeses,
                    progreso = progresoEjercicio,
                    periodoAbierto = periodoAbierto,
                    primaryColor = colorScheme.primary
                )
            }

            item(key = "header_meses") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MESES DEL EJERCICIO",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "${(progresoEjercicio * 100).toInt()}% cubierto",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }

            items(
                items = MesesDelAnio,
                key = { it.first }
            ) { (mes, nombreMes) ->
                val periodo = periodosDelAnio[mes]

                PeriodoMesCard(
                    nombre = nombreMes,
                    numeroMes = mes,
                    periodo = periodo,
                    primaryColor = colorScheme.primary,
                    onClick = {
                        if (periodo != null) {
                            onPeriodoClick(periodo.id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ResumenEjercicioCard(
    anio: Int,
    registrados: Int,
    total: Int,
    progreso: Float,
    periodoAbierto: Periodo?,
    primaryColor: Color
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(primaryColor.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ejercicio fiscal $anio",
                        color = colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$registrados de $total meses registrados",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }

                if (periodoAbierto != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ColorAbierto.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ColorAbierto.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(ColorAbierto, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = periodoAbierto.nombre,
                                color = ColorAbierto,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (periodoAbierto != null) ColorAbierto else primaryColor,
                trackColor = colorScheme.surfaceVariant.copy(alpha = 0.65f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PeriodoMesCard(
    nombre: String,
    numeroMes: Int,
    periodo: Periodo?,
    primaryColor: Color,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val habilitado = periodo != null

    val estado = when {
        periodo == null -> EstadoMes.NO_INICIADO
        periodo.estado.equals("Abierto", ignoreCase = true) -> EstadoMes.ABIERTO
        periodo.estado.equals("Cerrado", ignoreCase = true) -> EstadoMes.CERRADO
        else -> EstadoMes.OTRO
    }

    val colorDestino = when (estado) {
        EstadoMes.ABIERTO -> ColorAbierto
        EstadoMes.CERRADO -> ColorCerrado
        EstadoMes.NO_INICIADO -> colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        EstadoMes.OTRO -> primaryColor
    }

    val colorEstado by animateColorAsState(
        targetValue = colorDestino,
        label = "colorEstadoMes"
    )

    val textoEstado = when (estado) {
        EstadoMes.ABIERTO -> "Abierto"
        EstadoMes.CERRADO -> "Cerrado"
        EstadoMes.NO_INICIADO -> "No iniciado"
        EstadoMes.OTRO -> periodo?.estado?.takeIf { it.isNotBlank() } ?: "Sin registrar"
    }

    val contenedorFondo = when (estado) {
        EstadoMes.ABIERTO -> ColorAbierto.copy(alpha = 0.05f)
        EstadoMes.NO_INICIADO -> colorScheme.surface.copy(alpha = 0.72f)
        else -> colorScheme.surface
    }

    val borde = when (estado) {
        EstadoMes.ABIERTO -> BorderStroke(1.2.dp, ColorAbierto.copy(alpha = 0.45f))
        EstadoMes.NO_INICIADO -> BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.22f))
        else -> BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.38f))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (habilitado) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(16.dp),
        color = contenedorFondo,
        tonalElevation = if (estado == EstadoMes.ABIERTO) 2.dp else 0.dp,
        border = borde
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        color = when (estado) {
                            EstadoMes.ABIERTO -> ColorAbierto.copy(alpha = 0.14f)
                            EstadoMes.CERRADO -> colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            EstadoMes.OTRO -> primaryColor.copy(alpha = 0.12f)
                            EstadoMes.NO_INICIADO -> colorScheme.surfaceVariant.copy(alpha = 0.32f)
                        },
                        shape = RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "%02d".format(numeroMes),
                    color = colorEstado,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nombre,
                    color = if (estado == EstadoMes.NO_INICIADO) {
                        colorScheme.onSurface.copy(alpha = 0.58f)
                    } else {
                        colorScheme.onSurface
                    },
                    fontSize = 15.sp,
                    fontWeight = if (estado == EstadoMes.ABIERTO) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (periodo != null && periodo.nombre.isNotBlank() && !periodo.nombre.equals(nombre, ignoreCase = true)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = periodo.nombre,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (estado) {
                    EstadoMes.ABIERTO -> ColorAbierto.copy(alpha = 0.12f)
                    EstadoMes.CERRADO -> colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    EstadoMes.OTRO -> primaryColor.copy(alpha = 0.10f)
                    EstadoMes.NO_INICIADO -> Color.Transparent
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (estado) {
                            EstadoMes.ABIERTO -> Icons.Outlined.CheckCircle
                            EstadoMes.CERRADO -> Icons.Outlined.Lock
                            EstadoMes.NO_INICIADO -> Icons.Outlined.RadioButtonUnchecked
                            EstadoMes.OTRO -> Icons.Outlined.Info
                        },
                        contentDescription = null,
                        tint = colorEstado,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = textoEstado,
                        color = colorEstado,
                        fontSize = 11.sp,
                        fontWeight = if (estado == EstadoMes.ABIERTO) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            if (habilitado) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "Ver detalle de $nombre",
                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private enum class EstadoMes {
    ABIERTO,
    CERRADO,
    NO_INICIADO,
    OTRO
}