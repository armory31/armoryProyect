/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.ArmoryColors

/**
 * Objeto centralizador de estilos, colores, formas y dimensiones por defecto para todos
 * los diálogos modales, emergentes (pop-ups) y hojas inferiores (bottom sheets) de la aplicación.
 */
object ArmoryDialogDefaults {

    // =========================================================================
    // CONTENEDOR
    // =========================================================================

    /**
     * Controla la forma y el redondeo de las esquinas del contenedor principal de los diálogos.
     * Se observa en la superficie modal de [DefaultDialog], [ActionPromptDialog], [ListDialog], etc.
     */
    val shape: Shape
        @Composable get() = AlertDialogDefaults.shape

    /**
     * Controla el color de fondo del contenedor de los diálogos estándar.
     * Se observa como el fondo del cuerpo en todos los diálogos centrados.
     */
    val containerColor: Color
        @Composable get() = AlertDialogDefaults.containerColor

    /**
     * Controla la elevación tonal (sombra y nivel de tono) del contenedor de diálogos.
     * Se observa en la superficie elevada de los diálogos modales sobre el contenido posterior.
     */
    val tonalElevation: Dp
        get() = AlertDialogDefaults.TonalElevation

    /**
     * Controla el relleno interno (padding) dentro de la tarjeta contenedora de diálogos.
     * Se observa alrededor de los títulos, íconos y contenido de [DefaultDialog] y sus variantes.
     */
    val contentPadding: PaddingValues
        get() = PaddingValues(24.dp)

    /**
     * Controla el margen o relleno de pantalla externo alrededor del cuadro modal.
     * Se observa en los márgenes exteriores de los diálogos en pantalla completa/parcial.
     */
    val dialogScreenPadding: PaddingValues
        get() = PaddingValues(24.dp)

    /**
     * Controla la forma y el redondeo de las esquinas del contenedor de pop-ups flotantes.
     * Se observa en la superficie emergente de [DownloadProgressPopup].
     */
    val popupShape: Shape
        get() = RoundedCornerShape(16.dp)

    /**
     * Controla el relleno interno (padding) dentro de pop-ups flotantes.
     * Se observa en el contenido de [DownloadProgressPopup].
     */
    val popupPadding: PaddingValues
        get() = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

    /**
     * Controla el ancho máximo para diálogos de selección de color.
     * Se observa limitando el ancho horizontal de [ColorPickerDialog].
     */
    val colorPickerMaxWidth: Dp
        get() = 560.dp

    /**
     * Controla la forma y redondeo de las esquinas del diálogo de ajustes de cuenta.
     * Se observa en [AccountSettingsDialog].
     */
    val accountSettingsShape: Shape
        get() = RoundedCornerShape(28.dp)

    /**
     * Controla el color de fondo del contenedor de ajustes de cuenta.
     * Se observa en la superficie modal de [AccountSettingsDialog].
     */
    val accountSettingsContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surface

    /**
     * Controla la elevación tonal del diálogo de ajustes de cuenta.
     * Se observa en la sombra flotante de [AccountSettingsDialog].
     */
    val accountSettingsTonalElevation: Dp
        get() = 8.dp

    /**
     * Controla el relleno exterior (padding superior y lateral) para el diálogo de ajustes de cuenta.
     * Se observa en la posición de presentación superior de [AccountSettingsDialog].
     */
    val accountSettingsPadding: PaddingValues
        get() = PaddingValues(top = 72.dp, start = 16.dp, end = 16.dp)

    /**
     * Controla el color de fondo del botón o medalla flotante de edición de portada.
     * Se observa sobre la miniatura en [EditPlaylistDialog].
     */
    val editBadgeContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    /**
     * Controla el tono del ícono dentro de la medalla de edición de portada.
     * Se observa en el ícono de lápiz en [EditPlaylistDialog].
     */
    val editBadgeIconTint: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /**
     * Controla la sombra proyectada de la medalla de edición de portada.
     * Se observa en la medalla flotante en [EditPlaylistDialog].
     */
    val editBadgeElevation: Dp
        get() = 6.dp

    /**
     * Controla la forma circular de la medalla de edición de portada.
     * Se observa en [EditPlaylistDialog].
     */
    val editBadgeShape: Shape
        get() = CircleShape

    /**
     * Controla la forma redondeada de la portada principal del playlist en edición.
     * Se observa en la carátula central de [EditPlaylistDialog].
     */
    val editPlaylistCoverShape: Shape
        get() = RoundedCornerShape(16.dp)

    /**
     * Controla el tamaño de la portada principal en el diálogo de edición de playlist.
     * Se observa en la carátula central de [EditPlaylistDialog].
     */
    val editPlaylistCoverSize: Dp
        get() = 140.dp

    /**
     * Controla el tamaño de las miniaturas de portada alternativas en la lista horizontal.
     * Se observa en [EditPlaylistDialog].
     */
    val editPlaylistSongCoverSize: Dp
        get() = 64.dp

    /**
     * Controla la forma redondeada de las miniaturas de portada en la lista de opciones.
     * Se observa en [EditPlaylistDialog].
     */
    val editPlaylistSongCoverShape: Shape
        get() = RoundedCornerShape(8.dp)

    /**
     * Controla la opacidad del ícono placeholder cuando no hay imagen disponible.
     * Se observa en [EditPlaylistDialog].
     */
    val editPlaylistPlaceholderIconAlpha: Float
        get() = 0.8f

    /**
     * Controla el relleno inferior de etiquetas explicativas en edición de playlist.
     * Se observa encima de la lista de portadas en [EditPlaylistDialog].
     */
    val editPlaylistLabelBottomPadding: PaddingValues
        get() = PaddingValues(bottom = 8.dp)

    /**
     * Coeficiente para calcular el tamaño relativo de la medalla de edición.
     */
    val editBadgeSizeRatio: Float
        get() = 0.34f

    /**
     * Coeficiente para calcular el padding relativo de la medalla de edición.
     */
    val editBadgePaddingRatio: Float
        get() = 0.06f

    /**
     * Coeficiente para calcular el tamaño relativo del ícono de la medalla.
     */
    val editBadgeIconSizeRatio: Float
        get() = 0.46f

    /**
     * Límite mínimo de tamaño para la medalla de edición.
     */
    val editBadgeSizeMin: Dp
        get() = 36.dp

    /**
     * Límite máximo de tamaño para la medalla de edición.
     */
    val editBadgeSizeMax: Dp
        get() = 48.dp

    /**
     * Límite mínimo de padding para la medalla de edición.
     */
    val editBadgePaddingMin: Dp
        get() = 4.dp

    /**
     * Límite máximo de padding para la medalla de edición.
     */
    val editBadgePaddingMax: Dp
        get() = 10.dp

    /**
     * Límite mínimo de tamaño de ícono para la medalla de edición.
     */
    val editBadgeIconSizeMin: Dp
        get() = 18.dp

    /**
     * Límite máximo de tamaño de ícono para la medalla de edición.
     */
    val editBadgeIconSizeMax: Dp
        get() = 24.dp

    /**
     * Controla el relleno interior adicional alrededor del título y contenido en avisos de confirmación.
     * Se observa en [ActionPromptDialog].
     */
    val actionPromptInnerPadding: PaddingValues
        get() = PaddingValues(12.dp)

    /**
     * Controla el relleno vertical para diálogos basados en listas.
     * Se observa en [ListDialog].
     */
    val listDialogPadding: PaddingValues
        get() = PaddingValues(vertical = 24.dp)

    /**
     * Controla la altura máxima para el diálogo de revisión de selección.
     * Se observa limitando la lista en [AddReviewDialog].
     */
    val reviewDialogMaxHeight: Dp
        get() = 320.dp

    /**
     * Controla la altura máxima para el flujo de asignación de etiquetas.
     * Se observa en la lista de etiquetas de [AssignTagsDialog].
     */
    val assignTagsMaxHeight: Dp
        get() = 200.dp

    /**
     * Controla la altura máxima para el selector de playlists al asignar etiquetas.
     * Se observa en la lista de playlists de [AssignTagsToPlaylistsDialog].
     */
    val assignPlaylistsMaxHeight: Dp
        get() = 360.dp

    /**
     * Controla la forma y redondeo de las tarjetas de grupos de regiones.
     * Se observa en [RegionGroupsEditorDialog].
     */
    val regionGroupCardShape: Shape
        get() = RoundedCornerShape(16.dp)

    /**
     * Controla el relleno interno de las tarjetas de grupos de regiones.
     * Se observa en [RegionGroupsEditorDialog].
     */
    val regionGroupCardPadding: PaddingValues
        get() = PaddingValues(12.dp)

    /**
     * Controla la separación entre ítems de grupos de regiones.
     */
    val regionGroupItemSpacing: Dp
        get() = 8.dp

    /**
     * Controla el espaciado pequeño entre filas en tarjetas de grupos de regiones.
     */
    val regionGroupSmallSpacer: Dp
        get() = 6.dp

    /**
     * Controla el tamaño de ícono para el botón de añadir en tarjetas de regiones.
     */
    val regionGroupAddButtonIconSize: Dp
        get() = 18.dp

    /**
     * Controla el relleno de cada opción en la lista de grupos de regiones.
     * Se observa en [RegionGroupsEditorDialog].
     */
    val regionGroupItemPadding: PaddingValues
        get() = PaddingValues(vertical = 4.dp, horizontal = 4.dp)

    /**
     * Controla el relleno superior del botón de añadir grupo.
     * Se observa en [RegionGroupsEditorDialog].
     */
    val regionGroupAddButtonTopPadding: PaddingValues
        get() = PaddingValues(top = 4.dp)

    /**
     * Controla el ancho del espaciador entre elementos horizontales en grupos de regiones.
     * Se observa en [RegionGroupsEditorDialog].
     */
    val regionGroupRowSpacerWidth: Dp
        get() = 8.dp

    /**
     * Controla el tamaño de la miniatura de canción en el diálogo de revisión.
     * Se observa en [AddReviewDialog].
     */
    val reviewItemThumbnailSize: Dp
        get() = 36.dp

    /**
     * Controla la forma redondeada de la miniatura en el diálogo de revisión.
     * Se observa en [AddReviewDialog].
     */
    val reviewItemThumbnailShape: Shape
        get() = RoundedCornerShape(6.dp)

    /**
     * Controla el tamaño del ícono de eliminación en el diálogo de revisión.
     * Se observa en [AddReviewDialog].
     */
    val reviewItemIconSize: Dp
        get() = 18.dp

    /**
     * Controla el relleno de la fila de cada canción/contenedor en el diálogo de revisión.
     * Se observa en [AddReviewDialog].
     */
    val reviewItemRowPadding: PaddingValues
        get() = PaddingValues(horizontal = 12.dp, vertical = 6.dp)

    /**
     * Controla el relleno vertical del contenedor durante el procesamiento en revisión de selección.
     * Se observa en [AddReviewDialog].
     */
    val reviewProcessingPadding: PaddingValues
        get() = PaddingValues(vertical = 24.dp)

    /**
     * Controla la altura del espaciador entre el indicador de progreso y el texto descriptivo.
     * Se observa en [AddReviewDialog].
     */
    val reviewProcessingSpacerHeight: Dp
        get() = 16.dp

    /**
     * Controla el espacio entre la miniatura de canción y los detalles en el diálogo de revisión.
     * Se observa en [AddReviewDialog].
     */
    val reviewItemThumbnailSpacing: Dp
        get() = 10.dp

    /**
     * Controla los contenedores de estado de carga o error en la inspección de colecciones.
     * Se observa en [CollectionInspectDialog].
     */
    val inspectStatePadding: PaddingValues
        get() = PaddingValues(24.dp)

    /**
     * Controla la separación entre la miniatura y el texto en la inspección de colecciones.
     * Se observa en [CollectionInspectDialog].
     */
    val inspectItemThumbnailSpacing: Dp
        get() = 12.dp

    /**
     * Controla el tamaño de la miniatura de canción en la inspección de colecciones.
     * Se observa en [CollectionInspectDialog].
     */
    val inspectItemThumbnailSize: Dp
        get() = 40.dp

    /**
     * Controla la forma redondeada de la miniatura en la inspección de colecciones.
     * Se observa en [CollectionInspectDialog].
     */
    val inspectItemThumbnailShape: Shape
        get() = RoundedCornerShape(8.dp)

    /**
     * Controla el relleno de la fila de encabezado en la inspección de colecciones.
     * Se observa en [CollectionInspectDialog].
     */
    val inspectItemHeaderPadding: PaddingValues
        get() = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

    /**
     * Controla el relleno de cada fila de canción en la inspección de colecciones.
     * Se observa en [CollectionInspectDialog].
     */
    val inspectItemRowPadding: PaddingValues
        get() = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

    /**
     * Controla el relleno alrededor del mensaje informativo cuando no hay etiquetas disponibles.
     * Se observa en [AssignTagsDialog].
     */
    val noTagsMessagePadding: PaddingValues
        get() = PaddingValues(vertical = 16.dp)

    /**
     * Controla el relleno horizontal de la etiqueta informativa complementaria.
     * Se observa en [InfoLabel].
     */
    val infoLabelPadding: PaddingValues
        get() = PaddingValues(horizontal = 8.dp)

    /**
     * Controla el relleno del texto en la etiqueta informativa complementaria.
     * Se observa en [InfoLabel].
     */
    val infoTextPadding: PaddingValues
        get() = PaddingValues(horizontal = 4.dp)

    /**
     * Controla el relleno interno del ícono informativo.
     * Se observa en [InfoLabel].
     */
    val infoIconPadding: PaddingValues
        get() = PaddingValues(4.dp)

    /**
     * Controla la separación inferior debajo de los campos de texto en diálogos multifoco.
     * Se observa en [TextFieldDialog].
     */
    val textFieldPaddingBottom: PaddingValues
        get() = PaddingValues(bottom = 12.dp)

    /**
     * Controla el relleno de la barra de encabezado en el navegador de importación web.
     * Se observa en [WebImportDialog].
     */
    val webImportHeaderPadding: PaddingValues
        get() = PaddingValues(horizontal = 8.dp, vertical = 4.dp)

    /**
     * Controla el relleno del cuadro de aviso sobre inicio de sesión en el navegador web.
     * Se observa en [WebImportDialog].
     */
    val webImportNoticePadding: PaddingValues
        get() = PaddingValues(horizontal = 12.dp, vertical = 6.dp)

    /**
     * Controla la altura de la barra de progreso de carga web.
     * Se observa en [WebImportDialog].
     */
    val webImportProgressBarHeight: Dp
        get() = 3.dp

    // =========================================================================
    // TEXTO
    // =========================================================================

    /**
     * Controla el color del título de los diálogos.
     * Se observa en los encabezados principales de [DefaultDialog], [ActionPromptDialog], [TagsManagementDialog], etc.
     */
    val titleColor: Color
        @Composable get() = AlertDialogDefaults.titleContentColor

    /**
     * Controla el color del texto principal del cuerpo dentro de diálogos y pop-ups.
     * Se observa en las etiquetas principales, entradas de texto y elementos de listas.
     */
    val bodyColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface

    /**
     * Controla el color del texto secundario o sutil dentro de diálogos y pop-ups.
     * Se observa en subtítulos, textos explicativos, conteos e información secundaria.
     */
    val secondaryTextColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /**
     * Controla el color del ícono de encabezado en los diálogos modales.
     * Se observa en la parte superior central de [DefaultDialog] cuando incluye un ícono distintivo.
     */
    val iconColor: Color
        @Composable get() = AlertDialogDefaults.iconContentColor

    /**
     * Controla el tono del ícono informativo en etiquetas complementarias.
     * Se observa en [InfoLabel].
     */
    val infoIconTint: Color
        @Composable get() = MaterialTheme.colorScheme.secondary

    /**
     * Controla la separación vertical entre el ícono de encabezado y el título en diálogos.
     * Se observa en [DefaultDialog].
     */
    val iconTitleSpacerHeight: Dp
        get() = 16.dp

    /**
     * Controla la separación vertical entre el título y el cuerpo del diálogo.
     * Se observa en [DefaultDialog].
     */
    val titleContentSpacerHeight: Dp
        get() = 16.dp

    /**
     * Controla la separación vertical entre el cuerpo del diálogo y la fila de botones.
     * Se observa en [DefaultDialog].
     */
    val contentButtonsSpacerHeight: Dp
        get() = 24.dp

    /**
     * Controla el estilo tipográfico para la barra de título del navegador de importación web.
     * Se observa en [WebImportDialog].
     */
    val webImportTitleStyle: TextStyle
        @Composable get() = MaterialTheme.typography.titleMedium

    /**
     * Controla el estilo tipográfico para el cuadro de aviso del navegador de importación web.
     * Se observa en [WebImportDialog].
     */
    val webImportNoticeStyle: TextStyle
        @Composable get() = MaterialTheme.typography.labelSmall

    /**
     * Controla el tamaño de fuente para el cuadro de aviso de importación web.
     * Se observa en [WebImportDialog].
     */
    val webImportNoticeFontSize: TextUnit
        get() = 11.sp

    /**
     * Controla la altura de línea para el cuadro de aviso de importación web.
     * Se observa en [WebImportDialog].
     */
    val webImportNoticeLineHeight: TextUnit
        get() = 14.sp

    // =========================================================================
    // ACENTOS Y BOTONES
    // =========================================================================

    /**
     * Controla el color de acento principal para resalte en diálogos y selecciones.
     * Se observa en resaltados dorados de confirmación, etiquetas activas y botones destacados.
     */
    val accentColor: Color
        @Composable get() = ArmoryColors.Gold1

    /**
     * Controla el color del texto y la acción para los botones de confirmación (Aceptar / Guardar).
     * Se observa en el botón de confirmación positivo de [DefaultDialog], [ActionPromptDialog], etc.
     */
    val confirmButtonColor: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    /**
     * Controla el color del texto y la acción para los botones de cancelación o descarte.
     * Se observa en los botones de "Cancelar" o "Cerrar" en los diálogos modales.
     */
    val cancelButtonColor: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    /**
     * Controla el color de mensajes de error o advertencia destructiva.
     * Se observa en etiquetas de descargas fallidas y alertas de error en pop-ups.
     */
    val errorColor: Color
        @Composable get() = MaterialTheme.colorScheme.error

    /**
     * Controla el color de borde para elementos o carátulas seleccionadas.
     * Se observa en el borde de la portada seleccionada en [EditPlaylistDialog].
     */
    val selectedBorderColor: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    /**
     * Controla el color de borde para elementos o carátulas no seleccionadas.
     * Se observa en los bordes de las portadas alternativas en [EditPlaylistDialog].
     */
    val unselectedBorderColor: Color
        @Composable get() = MaterialTheme.colorScheme.outlineVariant

    /**
     * Controla el grosor de borde cuando un ítem de portada está seleccionado.
     */
    val selectedBorderWidth: Dp
        get() = 2.dp

    /**
     * Controla el grosor de borde cuando un ítem de portada no está seleccionado.
     */
    val unselectedBorderWidth: Dp
        get() = 1.dp

    /**
     * Controla el grosor de borde para fichas/etiquetas seleccionadas.
     * Se observa en [TagChip].
     */
    val selectedChipBorderWidth: Dp
        get() = 2.5.dp

    /**
     * Controla el relleno inicial (start) para la ficha de etiqueta.
     * Se observa en [TagChip].
     */
    val tagChipStartPadding: Dp
        get() = 8.dp

    /**
     * Controla el relleno final (end) para la ficha editable con botón de cierre.
     * Se observa en [TagChip].
     */
    val tagChipEditableEndPadding: Dp
        get() = 4.dp

    /**
     * Controla el relleno final (end) estándar para la ficha de etiqueta.
     * Se observa en [TagChip].
     */
    val tagChipDefaultEndPadding: Dp
        get() = 12.dp

    /**
     * Controla el relleno vertical (top/bottom) para la ficha de etiqueta.
     * Se observa en [TagChip].
     */
    val tagChipVerticalPadding: Dp
        get() = 6.dp

    /**
     * Controla la separación entre el texto y el botón de eliminación en la ficha.
     * Se observa en [TagChip].
     */
    val tagChipRemoveSpacerWidth: Dp
        get() = 2.dp

    /**
     * Controla la separación horizontal entre botones de acción dentro de la fila de botones de diálogos.
     * Se observa en la alineación de acciones en [DefaultDialog].
     */
    val buttonSpacing: Dp
        get() = 8.dp

    /**
     * Espaciador vertical pequeño común (8.dp) para usar en diálogos.
     */
    val smallSpacerHeight: Dp
        get() = 8.dp

    /**
     * Espaciador vertical mediano común (12.dp) para usar en diálogos.
     */
    val mediumSpacerHeight: Dp
        get() = 12.dp

    /**
     * Espaciador vertical estándar común (16.dp) para usar en diálogos.
     */
    val standardSpacerHeight: Dp
        get() = 16.dp

    /**
     * Controla el color de fondo para botones rellenos [Button] en diálogos.
     * Se observa en los botones principales de acción de [ArtistSeparatorsDialog], [TagsManagementDialog], etc.
     */
    val buttonContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    /**
     * Controla el color del texto e ícono dentro de botones rellenos [Button].
     * Se observa sobre la superficie del botón principal en los diálogos.
     */
    val buttonContentColor: Color
        @Composable get() = MaterialTheme.colorScheme.onPrimary

    /**
     * Controla el color de fondo para botones deshabilitados.
     * Se observa cuando una acción en un diálogo aún no es válida.
     */
    val disabledButtonContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    /**
     * Controla el color del texto para botones deshabilitados.
     * Se observa en las etiquetas deshabilitadas de los botones de acción.
     */
    val disabledButtonContentColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)

    /**
     * Colección central de colores por defecto para botones rellenos [Button].
     * Se utiliza para dar formato coherente a las acciones principales en diálogos.
     */
    val buttonColors: ButtonColors
        @Composable get() = ButtonDefaults.buttonColors(
            containerColor = buttonContainerColor,
            contentColor = buttonContentColor,
            disabledContainerColor = disabledButtonContainerColor,
            disabledContentColor = disabledButtonContentColor,
        )

    /**
     * Controla el color de texto para botones planos [TextButton] en diálogos.
     * Se observa en las acciones secundarias de cancelación y descarte.
     */
    val textButtonColor: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    /**
     * Controla el color de texto para botones planos [TextButton] deshabilitados.
     * Se observa cuando una acción plana en un diálogo no está disponible.
     */
    val disabledTextButtonColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)

    /**
     * Colección central de colores por defecto para botones planos [TextButton].
     * Se utiliza en todos los diálogos para botones de cancelar, restablecer y opciones secundarias.
     */
    val textButtonColors: ButtonColors
        @Composable get() = ButtonDefaults.textButtonColors(
            contentColor = textButtonColor,
            disabledContentColor = disabledTextButtonColor,
        )

    /**
     * Controla el color de texto e ícono para botones con borde [OutlinedButton].
     * Se observa en opciones de importación en [CreatePlaylistDialog].
     */
    val outlinedButtonContentColor: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    /**
     * Controla el color del borde perimetral para botones [OutlinedButton].
     * Se observa en el trazo exterior de botones contorneados.
     */
    val outlinedButtonBorderColor: Color
        @Composable get() = MaterialTheme.colorScheme.outline

    /**
     * Colección central de colores por defecto para botones contorneados [OutlinedButton].
     * Se utiliza en [CreatePlaylistDialog] para las opciones secundarias de importación.
     */
    val outlinedButtonColors: ButtonColors
        @Composable get() = ButtonDefaults.outlinedButtonColors(
            contentColor = outlinedButtonContentColor,
        )

    /**
     * Colección central de colores por defecto para casillas de verificación [Checkbox] en diálogos.
     * Se utiliza en [AssignTagsDialog] y [CollectionInspectDialog].
     */
    val checkboxColors: CheckboxColors
        @Composable get() = CheckboxDefaults.colors(
            checkedColor = accentColor,
        )

    /**
     * Controla el color de fondo para la franja de aviso informativo del navegador web.
     * Se observa exclusivamente en [WebImportDialog].
     */
    val webImportNoticeBackground: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    /**
     * Controla la forma circular del botón de eliminación dentro de una ficha.
     */
    val chipRemoveShape: Shape
        get() = CircleShape

    /**
     * Opacidad de fondo del contenido secundario en fichas/etiquetas.
     */
    val chipAlpha: Float
        get() = 0.2f

    /**
     * Controla el contorno y forma de las fichas/etiquetas (chips).
     * Se observa en [EditableTagChip], [SeparatorChip] y etiquetas de filtros.
     */
    val chipShape: Shape
        get() = RoundedCornerShape(20.dp)

    /**
     * Controla el color de fondo por defecto para fichas/etiquetas secundarias.
     * Se observa en las fichas no seleccionadas en [TagsManagementDialog] y [ArtistSeparatorsDialog].
     */
    val chipContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    /**
     * Controla el color del borde perimetral de las fichas/etiquetas.
     * Se observa en las fichas de [ArtistSeparatorsDialog] y [TagsManagementDialog].
     */
    val chipBorderColor: Color
        @Composable get() = MaterialTheme.colorScheme.outline

    /**
     * Controla el color de texto primario dentro de las fichas/etiquetas.
     * Se observa en los símbolos o textos de [SeparatorChip].
     */
    val chipContentColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /**
     * Controla el fondo del botón de eliminación dentro de una ficha.
     * Se observa en la 'X' de cierre en [SeparatorChip] y [EditableTagChip].
     */
    val chipRemoveBackground: Color
        @Composable get() = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)

    /**
     * Opacidad de fondo cuando una ficha está seleccionada.
     */
    val tagChipSelectedAlpha: Float
        get() = 0.35f

    /**
     * Opacidad de fondo cuando una ficha no está seleccionada.
     */
    val tagChipUnselectedAlpha: Float
        get() = 0.12f

    /**
     * Tamaño del ícono de verificación dentro de una ficha seleccionada.
     */
    val tagChipCheckIconSize: Dp
        get() = 12.dp

    /**
     * Tamaño del círculo de color en la ficha simple [TagChip].
     */
    val tagChipColorCircleSize: Dp
        get() = 16.dp

    /**
     * Espaciado entre íconos y texto dentro de [TagChip].
     */
    val tagChipSpacing: Dp
        get() = 6.dp

    /**
     * Controla la separación estándar por defecto entre fichas/etiquetas.
     * Se observa en [AssignTagsDialog], [PlaylistTagChips] y [TagsFilterChips].
     */
    val chipSpacing: Dp
        get() = 8.dp

    /**
     * Controla el relleno interno de las fichas/etiquetas sencillas.
     * Se observa en las etiquetas de [EditableTagChip].
     */
    val chipPadding: PaddingValues
        get() = PaddingValues(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)

    /**
     * Controla el relleno interno de las fichas/etiquetas con separador de artistas.
     * Se observa en [SeparatorChip].
     */
    val separatorChipPadding: PaddingValues
        get() = PaddingValues(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)

    /**
     * Controla la forma redondeada del texto dentro de las fichas de etiquetas.
     * Se observa en el fondo del texto en [EditableTagChip].
     */
    val chipTextShape: Shape
        get() = RoundedCornerShape(4.dp)

    /**
     * Controla el grosor de borde para las fichas editables.
     * Se observa en [EditableTagChip].
     */
    val chipBorderWidth: Dp
        get() = 1.5.dp

    /**
     * Controla el grosor de borde para las fichas separadoras.
     * Se observa en [SeparatorChip].
     */
    val separatorChipBorderWidth: Dp
        get() = 1.dp

    /**
     * Controla el tamaño del círculo de color interno de la ficha de etiqueta.
     * Se observa a la izquierda del texto en [EditableTagChip].
     */
    val chipColorCircleSize: Dp
        get() = 20.dp

    /**
     * Controla el tamaño del botón circular de eliminación dentro de una ficha.
     * Se observa en la 'X' de cierre de las fichas.
     */
    val chipRemoveButtonSize: Dp
        get() = 24.dp

    /**
     * Controla el tamaño del ícono 'X' de eliminación dentro de una ficha.
     * Se observa en [EditableTagChip] y [SeparatorChip].
     */
    val chipRemoveIconSize: Dp
        get() = 14.dp

    /**
     * Controla la forma circular del botón flotante para añadir elementos.
     * Se observa en el botón '+' de [TagsManagementDialog] y [ArtistSeparatorsDialog].
     */
    val addButtonShape: Shape
        get() = CircleShape

    /**
     * Controla el color de fondo del botón circular de añadir.
     * Se observa en el botón '+' de selección de etiquetas o separadores.
     */
    val addButtonContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    /**
     * Controla el color de borde del botón circular de añadir.
     * Se observa alrededor del botón '+' de agregar símbolos o etiquetas.
     */
    val addButtonBorderColor: Color
        @Composable get() = MaterialTheme.colorScheme.outline

    /**
     * Controla el tono del ícono '+' dentro del botón circular de añadir.
     * Se observa en el ícono central de [ArtistSeparatorsDialog] y [TagsManagementDialog].
     */
    val addButtonIconTint: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /**
     * Controla el tamaño (ancho y alto) del botón circular de añadir.
     * Se observa en el tamaño del botón '+' en diálogos de gestión.
     */
    val addButtonSize: Dp
        get() = 40.dp

    /**
     * Controla el tamaño de cada ítem de color en el selector de color.
     * Se observa en las opciones no seleccionadas de [ColorPickerDialog].
     */
    val colorPickerItemSize: Dp
        get() = 40.dp

    /**
     * Controla el tamaño ampliado del ítem de color seleccionado en el selector de color.
     * Se observa en la opción seleccionada de [ColorPickerDialog].
     */
    val colorPickerSelectedItemSize: Dp
        get() = 48.dp

    /**
     * Controla el tamaño del ícono de verificación dentro de la opción de color seleccionada.
     * Se observa en [ColorPickerDialog].
     */
    val colorPickerCheckIconSize: Dp
        get() = 24.dp

    /**
     * Controla el tono del ícono de verificación dentro de la opción de color seleccionada.
     * Se observa en [ColorPickerDialog].
     */
    val colorPickerCheckIconTint: Color
        get() = Color.White

    /**
     * Colección central de colores por defecto para campos de texto [TextField] y [OutlinedTextField].
     * Se utiliza en [TextFieldDialog], [EditPlaylistDialog], [CreatePlaylistDialog], etc.
     */
    val textFieldColors: TextFieldColors
        @Composable get() = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        )

    // =========================================================================
    // BOTTOM SHEETS
    // =========================================================================

    /**
     * Controla el color de fondo estándar de las páginas en hojas inferiores desplegables.
     * Se observa como la superficie contenedora de [BottomSheetPage].
     */
    val bottomSheetBackground: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceColorAtElevation(NavigationBarDefaults.Elevation)

    /**
     * Controla el color de fondo por defecto de los menús en hojas inferiores.
     * Se observa como el fondo del contenedor en [BottomSheetMenu].
     */
    val bottomSheetMenuBackground: Color
        @Composable get() = MaterialTheme.colorScheme.surface

    /**
     * Controla el color del velo de fondo (scrim) detrás de una Bottom Sheet cuando está visible.
     * Se observa oscureciendo la pantalla posterior mientras la hoja inferior está abierta.
     */
    val scrimColor: Color
        @Composable get() = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)

    /**
     * Controla el ancho por defecto de la barra de arrastre (handle) superior de las Bottom Sheets.
     * Se observa por defecto en [BottomSheetHandle].
     */
    val handleWidth: Dp
        get() = 36.dp

    /**
     * Controla la altura de la barra de arrastre (handle) superior de las Bottom Sheets.
     * Se observa en la barra táctil superior de las Bottom Sheets.
     */
    val handleHeight: Dp
        get() = 4.dp

    /**
     * Controla la forma y redondeo de la barra de arrastre (handle) superior de las Bottom Sheets.
     * Se observa en los bordes redondeados del indicador visual de arrastre.
     */
    val handleShape: Shape
        get() = RoundedCornerShape(2.dp)

    /**
     * Controla el color de la barra de arrastre (handle) superior de las Bottom Sheets.
     * Se observa como la línea indicador visual de deslizamiento superior.
     */
    val handleColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)

    /**
     * Controla el margen vertical superior e inferior del indicador de arrastre (handle).
     * Se observa encima y debajo del handle en las Bottom Sheets.
     */
    val handleVerticalPadding: Dp
        get() = 12.dp

    // =========================================================================
    // PROGRESO
    // =========================================================================

    /**
     * Controla el color de los indicadores de progreso (barras y círculos de carga).
     * Se observa en [DownloadProgressPopup], la importación CSV en [CreatePlaylistDialog] y los procesos en [AddReviewDialog].
     */
    val progressIndicatorColor: Color
        @Composable get() = ArmoryColors.Gold1
}

/**
 * Diálogo modal base por defecto para la aplicación.
 * Ofrece un contenedor centrado con forma, elevación, títulos, íconos y fila de botones estandarizados.
 */
@Composable
fun DefaultDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    maxWidth: Dp = Dp.Unspecified,
    contentPadding: PaddingValues = ArmoryDialogDefaults.contentPadding,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    buttonsFillWidth: Boolean = false,
    buttonsArrangement: Arrangement.Horizontal = Arrangement.End,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    contentScrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(ArmoryDialogDefaults.dialogScreenPadding)
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            val surfaceModifier = Modifier
                .then(
                    when {
                        fillWidth -> Modifier.fillMaxWidth()
                        maxWidth != Dp.Unspecified -> Modifier.widthIn(max = maxWidth)
                        else -> Modifier
                    }
                )
                .heightIn(max = maxHeight)

            Surface(
                modifier = surfaceModifier,
                shape = ArmoryDialogDefaults.shape,
                color = ArmoryDialogDefaults.containerColor,
                tonalElevation = ArmoryDialogDefaults.tonalElevation,
            ) {
                Column(
                    modifier = modifier.padding(contentPadding),
                ) {
                    val bodyModifier =
                        if (contentScrollable) {
                            Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                        } else {
                            Modifier
                        }

                    Column(
                        horizontalAlignment = horizontalAlignment,
                        modifier = bodyModifier,
                    ) {
                        if (icon != null) {
                            CompositionLocalProvider(LocalContentColor provides ArmoryDialogDefaults.iconColor) {
                                Box(
                                    Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    icon()
                                }
                            }

                            Spacer(Modifier.height(ArmoryDialogDefaults.iconTitleSpacerHeight))
                        }
                        if (title != null) {
                            CompositionLocalProvider(LocalContentColor provides ArmoryDialogDefaults.titleColor) {
                                ProvideTextStyle(AppTypography.sectionStyle) {
                                    Box(
                                        Modifier.align(if (icon == null) Alignment.Start else Alignment.CenterHorizontally)
                                    ) {
                                        title()
                                    }
                                }
                            }

                            Spacer(Modifier.height(ArmoryDialogDefaults.titleContentSpacerHeight))
                        }

                        content()
                    }

                    if (buttons != null) {
                        Spacer(Modifier.height(ArmoryDialogDefaults.contentButtonsSpacerHeight))

                        val buttonRowModifier = if (buttonsFillWidth) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier.align(Alignment.End)
                        }

                        Row(
                            horizontalArrangement = buttonsArrangement,
                            modifier = buttonRowModifier
                        ) {
                            CompositionLocalProvider(LocalContentColor provides ArmoryDialogDefaults.confirmButtonColor) {
                                ProvideTextStyle(
                                    value = AppTypography.labelStyle
                                ) {
                                    buttons()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Componente visual común para el indicador de arrastre (handle) en la parte superior de las Bottom Sheets.
 * Permite especificar opcionalmente el ancho del indicador (por defecto [ArmoryDialogDefaults.handleWidth]).
 */
@Composable
fun BottomSheetHandle(
    modifier: Modifier = Modifier,
    width: Dp = ArmoryDialogDefaults.handleWidth,
) {
    Box(
        modifier = modifier
            .padding(vertical = ArmoryDialogDefaults.handleVerticalPadding)
            .size(width = width, height = ArmoryDialogDefaults.handleHeight)
            .clip(ArmoryDialogDefaults.handleShape)
            .background(ArmoryDialogDefaults.handleColor),
    )
}
