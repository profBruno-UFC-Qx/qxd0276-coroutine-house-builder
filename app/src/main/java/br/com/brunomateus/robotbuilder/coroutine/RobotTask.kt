package br.com.brunomateus.robotbuilder.coroutine

import br.com.brunomateus.robotbuilder.Status
import kotlinx.coroutines.delay

enum class Product(val description: String, val deliveryTime: Long) {
    DOORS("doors", 2_000),
    WINDOWS("windows", 3_000)
}

suspend fun order(
    item: Product,
    onUpdate: (Status, Float, String) -> Unit = { _, _, _ -> }
): Product {
    var msg = "🚚 ORDER EN ROUTE  >>> The ${item.description} are on the way!"
    onUpdate(Status.RUNNING, 0f, msg)

    val steps = 20
    val stepTime = item.deliveryTime / steps
    for (i in 1..steps) {
        delay(stepTime)
        onUpdate(Status.RUNNING, i / steps.toFloat(), msg)
    }

    msg = "📦 ORDER DELIVERED >>> Your ${item.description} have arrived."
    onUpdate(Status.COMPLETED, 1f, msg)

    return item
}

suspend fun perform(
    taskName: String,
    onUpdate: (Status, Float, String) -> Unit = { _, _, _ -> }
) {
    var msg = "🛠️ STARTING TASK   >>> $taskName"
    onUpdate(Status.RUNNING, 0f, msg)

    val steps = 10
    for (i in 1..steps) {
        delay(100) // total 1_000ms
        onUpdate(Status.RUNNING, i / steps.toFloat(), msg)
    }

    msg = "✅ FINISHED TASK   >>> $taskName"
    onUpdate(Status.COMPLETED, 1f, msg)
}
