@file:OptIn(ExperimentalCoroutinesApi::class)

package dev.xorkevin.multitool

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun QRDisplayTool() = ViewModelScope(QRDisplayViewModel::class) {
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.verticalScroll(scrollState)) {
        QRDisplayInput()
        QRDisplayOutput()
    }

}

@Composable
fun QRDisplayInput() {
    val qrDisplayViewModel: QRDisplayViewModel = scopedViewModel()
    var input by qrDisplayViewModel.input.collectAsStateWithLifecycle()
    TextField(
        value = input,
        onValueChange = { input = it },
        textStyle = TextStyle(fontFamily = FontFamily.Monospace),
        modifier = Modifier
            .padding(8.dp)
            .fillMaxWidth()
    )
}

@Composable
fun QRDisplayOutput() {
    val qrDisplayViewModel: QRDisplayViewModel = scopedViewModel()
    val bitMatrix by qrDisplayViewModel.bitMatrix.collectAsStateWithLifecycle()
    val backgroundColor = MaterialTheme.colorScheme.surface
    val foregroundColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = Modifier
            .padding(8.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {

        drawRect(color = backgroundColor)

        val matrix = bitMatrix ?: return@Canvas
        val matrixWidth = matrix.width
        val matrixHeight = matrix.height

        val cellWidth = this.size.width / matrixWidth
        val cellHeight = this.size.height / matrixHeight

        for (x in 0 until matrixWidth) {
            for (y in 0 until matrixHeight) {
                if (matrix.get(x, y)) {
                    drawRect(
                        color = foregroundColor, topLeft = Offset(x * cellWidth, y * cellHeight),
                        // Adding a tiny overlap to prevent sub-pixel gaps
                        size = Size(cellWidth + 0.5f, cellHeight + 0.5f)
                    )
                }
            }
        }
    }
}

class QRDisplayViewModel : ViewModel() {
    val input = MutableViewModelStateFlow("")

    val bitMatrix: StateFlow<BitMatrix?> = input.flow.mapLatest {
        delay(250.milliseconds)
        withContext(Dispatchers.Default) {
            if (it.isEmpty()) {
                return@withContext null
            }
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
                EncodeHintType.MARGIN to 1
            )
            QRCodeWriter().encode(it, BarcodeFormat.QR_CODE, 0, 0, hints)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)
}
