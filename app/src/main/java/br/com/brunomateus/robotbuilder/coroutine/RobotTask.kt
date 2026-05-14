package br.com.brunomateus.robotbuilder.coroutine

import kotlinx.coroutines.delay

enum class Product(val description: String, val deliveryTime: Long) {
    DOORS("doors", 2_000),
    WINDOWS("windows", 3_000)
}

suspend fun order(
    item: Product,
    onStatusUpdate: (String) -> Unit = {},
    onProgress: (Float) -> Unit = {}
): Product {
    val startMsg = "🚚 ORDER EN ROUTE  >>> The ${item.description} are on the way!"
    println(startMsg)
    onStatusUpdate(startMsg)

    val steps = 20
    val stepTime = item.deliveryTime / steps
    for (i in 1..steps) {
        delay(stepTime)
        onProgress(i / steps.toFloat())
    }

    val endMsg = "📦 ORDER DELIVERED >>> Your ${item.description} have arrived."
    println(endMsg)
    onStatusUpdate(endMsg)

    return item
}

suspend fun perform(
    taskName: String,
    onStatusUpdate: (String) -> Unit = {},
    onProgress: (Float) -> Unit = {}
) {
    val startMsg = "🛠️ STARTING TASK   >>> $taskName"
    println(startMsg)
    onStatusUpdate(startMsg)

    val steps = 10
    for (i in 1..steps) {
        delay(100) // total 1_000ms
        onProgress(i / steps.toFloat())
    }

    val endMsg = "✅ FINISHED TASK   >>> $taskName"
    println(endMsg)
    onStatusUpdate(endMsg)
}
