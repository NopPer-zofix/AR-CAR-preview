package com.driveview.ar.core.designsystem

import java.text.NumberFormat

/** Writes 14900 as 14,900, or the way the phone's language does it. */
fun formatNumber(number: Int): String = NumberFormat.getIntegerInstance().format(number)
