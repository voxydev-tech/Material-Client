package dev.materialclient

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Возвращает Windows лишнюю память: вскоре после запуска и когда вы уходите в другое окно. */
@Composable
internal fun MemoryTrim() {
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) {
        // Пока окном пользуются, уборку не делаем: она может дать короткую заминку.
        delay(if (focused) 20_000 else 3_000)
        withContext(Dispatchers.Default) { System.gc() }
    }
}
