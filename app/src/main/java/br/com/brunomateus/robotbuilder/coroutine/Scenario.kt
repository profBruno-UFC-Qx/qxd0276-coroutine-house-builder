package br.com.brunomateus.robotbuilder.coroutine

import br.com.brunomateus.robotbuilder.Status
import kotlinx.coroutines.*

// Tipos auxiliares para facilitar a assinatura das funções didáticas
typealias UIUpdate = (id: String, status: Status, progress: Float, msg: String?) -> Unit
typealias ErrorCheck = (id: String) -> Unit

enum class ScenarioType(val title: String, val description: String) {
    SEQUENCE("1. Tudo Sequencial", "Uma tarefa após a outra. Mostra como o tempo total é a soma de todos os atrasos."),
    PARALLEL_ORDERS("2. Pedidos em Paralelo", "Materiais são pedidos juntos, mas a obra espera tudo chegar para começar os tijolos."),
    IDEAL("3. Ideal (Estruturada)", "Concorrência Estruturada: Instalações começam assim que o material chega E a fundação está pronta.")
}

/**
 * Cenário 1: Rigorosamente sequencial.
 */
suspend fun runAllInSequence(
    update: UIUpdate, 
    check: ErrorCheck, 
    onJobCreated: (String, Job) -> Unit = { _, _ -> }
) = coroutineScope {
    // 1. Janelas
    val windowsJob = launch {
        order(Product.WINDOWS) { status, progress, msg ->
            check("order_w")
            update("order_w", status, progress, msg)
        }
    }
    onJobCreated("order_w", windowsJob)
    windowsJob.join()

    // 2. Portas
    val doorsJob = launch {
        order(Product.DOORS) { status, progress, msg ->
            check("order_d")
            update("order_d", status, progress, msg)
        }
    }
    onJobCreated("order_d", doorsJob)
    doorsJob.join()

    // 3. Tijolos
    val bricksJob = launch {
        perform("laying bricks") { status, progress, msg ->
            check("bricks")
            update("bricks", status, progress, msg)
        }
    }
    onJobCreated("bricks", bricksJob)
    bricksJob.join()

    // 4. Instalações (sequenciais)
    val installWJob = launch {
        perform("installing windows") { status, progress, msg ->
            check("install_w")
            update("install_w", status, progress, msg)
        }
    }
    onJobCreated("install_w", installWJob)
    installWJob.join()
    
    val installDJob = launch {
        perform("installing doors") { status, progress, msg ->
            check("install_d")
            update("install_d", status, progress, msg)
        }
    }
    onJobCreated("install_d", installDJob)
    installDJob.join()
}

/**
 * Cenário 2: Pedidos primeiro (paralelos), obra depois.
 */
suspend fun runOrdersFirst(
    update: UIUpdate, 
    check: ErrorCheck,
    onJobCreated: (String, Job) -> Unit = { _, _ -> }
) = coroutineScope {
    // Dispara pedidos ao mesmo tempo usando async
    val winOrder = async {
        order(Product.WINDOWS) { status, progress, msg ->
            check("order_w")
            update("order_w", status, progress, msg)
        }
    }
    onJobCreated("order_w", winOrder)

    val doorOrder = async {
        order(Product.DOORS) { status, progress, msg ->
            check("order_d")
            update("order_d", status, progress, msg)
        }
    }
    onJobCreated("order_d", doorOrder)

    // Aguarda materiais chegarem
    winOrder.await()
    doorOrder.await()

    // Inicia fundação
    val bricksJob = launch {
        perform("laying bricks") { status, progress, msg ->
            check("bricks")
            update("bricks", status, progress, msg)
        }
    }
    onJobCreated("bricks", bricksJob)
    bricksJob.join()

    // Instalações finais (paralelas)
    val i1 = launch {
        perform("install windows") { status, progress, msg ->
            check("install_w")
            update("install_w", status, progress, msg)
        }
    }
    onJobCreated("install_w", i1)

    val i2 = launch {
        perform("install doors") { status, progress, msg ->
            check("install_d")
            update("install_d", status, progress, msg)
        }
    }
    onJobCreated("install_d", i2)
    
    i1.join()
    i2.join()
}

/**
 * Cenário 3: Otimizado (Cenário Ideal).
 */
suspend fun runIdealScenario(
    update: UIUpdate, 
    check: ErrorCheck, 
    onJobCreated: (String, Job) -> Unit
) = coroutineScope {
    val brickJob = launch {
        perform("laying bricks") { status, progress, msg ->
            check("bricks")
            update("bricks", status, progress, msg)
        }
    }
    onJobCreated("bricks", brickJob)

    val wJob = launch {
        order(Product.WINDOWS) { status, progress, msg ->
            check("order_w")
            update("order_w", status, progress, msg)
        }
        brickJob.join()
        perform("installing windows") { status, progress, msg ->
            check("install_w")
            update("install_w", status, progress, msg)
        }
    }
    onJobCreated("order_w", wJob)
    onJobCreated("install_w", wJob)

    val dJob = launch {
        order(Product.DOORS) { status, progress, msg ->
            check("order_d")
            update("order_d", status, progress, msg)
        }
        brickJob.join()
        perform("installing doors") { status, progress, msg ->
            check("install_d")
            update("install_d", status, progress, msg)
        }
    }
    onJobCreated("order_d", dJob)
    onJobCreated("install_d", dJob)
}
