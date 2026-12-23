package com.parcelbox.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 직접 그린 벡터 아이콘 (24dp, 1.7~2.0 stroke).
 * Icon(tint = ...) 가 색을 덮어쓰므로 경로 색은 검정으로 둔다.
 */
object ParcelIcons {

    private val ink: SolidColor = SolidColor(Color.Black)

    val Box: ImageVector by lazy {
        ImageVector.Builder(
            name = "Box",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 2.8f)
                lineTo(20.5f, 7.2f)
                lineTo(20.5f, 16.8f)
                lineTo(12f, 21.2f)
                lineTo(3.5f, 16.8f)
                lineTo(3.5f, 7.2f)
                close()
                moveTo(3.5f, 7.2f)
                lineTo(12f, 11.6f)
                lineTo(20.5f, 7.2f)
                moveTo(12f, 11.6f)
                lineTo(12f, 21.2f)
                moveTo(7.8f, 5f)
                lineTo(16.2f, 9.4f)
            }
        }.build()
    }

    val Truck: ImageVector by lazy {
        ImageVector.Builder(
            name = "Truck",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.5f, 6.5f)
                lineTo(14.5f, 6.5f)
                lineTo(14.5f, 16.5f)
                lineTo(2.5f, 16.5f)
                close()
                moveTo(14.5f, 9.5f)
                lineTo(18.5f, 9.5f)
                lineTo(21.5f, 12.8f)
                lineTo(21.5f, 16.5f)
                lineTo(14.5f, 16.5f)
                moveTo(6.2f, 18.6f)
                arcToRelative(1.9f, 1.9f, 0f, true, true, 3.8f, 0f)
                arcToRelative(1.9f, 1.9f, 0f, true, true, -3.8f, 0f)
                moveTo(16f, 18.6f)
                arcToRelative(1.9f, 1.9f, 0f, true, true, 3.8f, 0f)
                arcToRelative(1.9f, 1.9f, 0f, true, true, -3.8f, 0f)
            }
        }.build()
    }

    val CheckCircle: ImageVector by lazy {
        ImageVector.Builder(
            name = "CheckCircle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(21f, 12f)
                arcToRelative(9f, 9f, 0f, false, true, -18f, 0f)
                arcToRelative(9f, 9f, 0f, false, true, 18f, 0f)
                moveTo(8f, 12.3f)
                lineTo(11f, 15.2f)
                lineTo(16.2f, 9.4f)
            }
        }.build()
    }

    val Settings: ImageVector by lazy {
        ImageVector.Builder(
            name = "Settings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(3.5f, 7f)
                lineTo(20.5f, 7f)
                moveTo(3.5f, 12f)
                lineTo(20.5f, 12f)
                moveTo(3.5f, 17f)
                lineTo(20.5f, 17f)
            }
            path(fill = ink) {
                moveTo(10.7f, 7f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -4.4f, 0f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 4.4f, 0f)
                moveTo(17.7f, 12f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -4.4f, 0f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 4.4f, 0f)
                moveTo(12.7f, 17f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -4.4f, 0f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 4.4f, 0f)
            }
        }.build()
    }

    val Plus: ImageVector by lazy {
        ImageVector.Builder(
            name = "Plus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy {
        ImageVector.Builder(
            name = "Copy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 9f)
                lineTo(19.5f, 9f)
                lineTo(19.5f, 20f)
                lineTo(9f, 20f)
                close()
                moveTo(15f, 9f)
                lineTo(15f, 4.5f)
                lineTo(4.5f, 4.5f)
                lineTo(4.5f, 15f)
                lineTo(9f, 15f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronRight",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.5f, 5.5f)
                lineTo(16f, 12f)
                lineTo(9.5f, 18.5f)
            }
        }.build()
    }

    val Shield: ImageVector by lazy {
        ImageVector.Builder(
            name = "Shield",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.2f)
                lineTo(19f, 6f)
                lineTo(19f, 11.6f)
                curveTo(19f, 15.8f, 16f, 18.9f, 12f, 20.8f)
                curveTo(8f, 18.9f, 5f, 15.8f, 5f, 11.6f)
                lineTo(5f, 6f)
                close()
                moveTo(9f, 11.8f)
                lineTo(11.2f, 14f)
                lineTo(15.2f, 9.6f)
            }
        }.build()
    }

    val Refresh: ImageVector by lazy {
        ImageVector.Builder(
            name = "Refresh",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19.5f, 8.5f)
                curveTo(18.2f, 5.5f, 15.3f, 3.8f, 12f, 3.8f)
                curveTo(7.5f, 3.8f, 3.8f, 7.5f, 3.8f, 12f)
                curveTo(3.8f, 16.5f, 7.5f, 20.2f, 12f, 20.2f)
                curveTo(16.5f, 20.2f, 20.2f, 16.5f, 20.2f, 12f)
                curveTo(20.2f, 10.8f, 20f, 9.6f, 19.5f, 8.5f)
                moveTo(16.6f, 8.9f)
                lineTo(19.6f, 8.7f)
                lineTo(19.8f, 5.7f)
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder(
            name = "Trash",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 7f)
                lineTo(19.5f, 7f)
                moveTo(9f, 7f)
                lineTo(9.5f, 4.5f)
                lineTo(14.5f, 4.5f)
                lineTo(15f, 7f)
                moveTo(6.5f, 7f)
                lineTo(7.5f, 19.5f)
                lineTo(16.5f, 19.5f)
                lineTo(17.5f, 7f)
                moveTo(10.2f, 10.5f)
                lineTo(10.2f, 16.5f)
                moveTo(13.8f, 10.5f)
                lineTo(13.8f, 16.5f)
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "Close",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    val External: ImageVector by lazy {
        ImageVector.Builder(
            name = "External",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14f, 4.5f)
                lineTo(19.5f, 4.5f)
                lineTo(19.5f, 10f)
                moveTo(19.5f, 4.5f)
                lineTo(11f, 13f)
                moveTo(9.5f, 6.5f)
                lineTo(5.5f, 6.5f)
                lineTo(5.5f, 18.5f)
                lineTo(17.5f, 18.5f)
                lineTo(17.5f, 14.5f)
            }
        }.build()
    }
}
